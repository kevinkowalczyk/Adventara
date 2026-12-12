# Events and Subsystem Integration

> Part of the [Campaign System documentation](index.md).

## Event execution

Campaign services publish through `DomainEventPublisher`; listeners declare
`@Subscribe` methods registered through their own lifecycle hooks. The shared greenrobot transport delivers synchronously on the
publishing thread. The lifecycle publishes the events of each transition after the log's lock is released, so a listener never runs while the log is locked. The event bus decouples features, but it does not provide asynchronous execution or a Bukkit main-thread transfer.

Campaign menu interaction and quest completion normally originate in the owning player context. Login-time eligibility evaluation is explicitly scheduled through `PlatformTaskScheduler` once the player has joined; the player data was already loaded during pre-login.

## Incoming events

### `CampaignInteractionEvent`

`CampaignListener` still accepts this semantic interaction event and delegates to
`CampaignInteractionUseCase`. The rebuilt menu controller calls the same incoming use case
directly; lifecycle validation resolves the player's current status:

| Status        | Action                 |
|---------------|------------------------|
| `AVAILABLE`   | activate the campaign  |
| `IN_PROGRESS` | select it for tracking |
| `LOCKED`      | ignore                 |
| `COMPLETED`   | ignore                 |
| missing       | ignore                 |

The application lifecycle, rather than the inventory, owns this interpretation. A crafted or stale click therefore still passes through lifecycle validation.

### `QuestCompletedEvent`

When a quest completes, `CampaignListener` takes the quest key from the event and uses the repository's reverse index to find its owning campaign. The campaign completes only if:

- the quest belongs to a campaign;
- the campaign definition exists;
- a completion rule exists;
- the quest is the configured final quest;
- the player's campaign status is `IN_PROGRESS`.

Standalone and non-final quests have no campaign completion side effect.

## Outgoing events

The `CampaignLog` records each event below when its transition applies, and the lifecycle publishes the recorded events after it has marked the player dirty. A rejected transition records nothing.

### `CampaignAvailableEvent`

Published once when a locked campaign satisfies its requirements and changes to `AVAILABLE`. An unlock pass publishes one event per campaign in campaign identifier order, and each campaign is already `AVAILABLE` when its event is published; later campaigns of the pass are still `LOCKED`. Notification presentation uses it to tell the player that a new campaign can be started.

### `CampaignActivatedEvent`

Published after a successful `AVAILABLE -> IN_PROGRESS` transition. It is not emitted for selection changes. The event implements `DebuggableEvent` and includes its campaign ID in structured debug output.

### `CampaignCompletedEvent`

Published after a successful `IN_PROGRESS -> COMPLETED` transition. Dependent campaigns are evaluated immediately afterwards.

### `CampaignTrackingChangedEvent` and `CampaignUntrackedEvent`

A deliberate selection change publishes `CampaignTrackingChangedEvent` with previous/new IDs.
`CampaignUntrackingUseCase.untrack(player, campaignId)` clears only the matching selection and
publishes `CampaignUntrackedEvent` once. Repeated untracking and mismatched IDs do nothing.
Completion clears its own selection through the existing completion flow and is covered by
`CampaignCompletedEvent`. Sidebar consumers refresh on all these events without changing pins.

## Integration with quest lifecycle

Campaigns narrow the set of campaign quests that the quest lifecycle may operate on:

```text
campaign activation
        │
        └─ QuestUnlockUseCase.unlockEligible(player, this campaign's quest keys)

global quest unlock/completion
        │
        └─ standalone + all IN_PROGRESS campaign quest keys

final quest completed
        │
        └─ complete owning campaign
```

Individual quest requirements are still evaluated by the quest lifecycle (`QuestUnlockUseCase`). Campaign activation does not blindly unlock every member quest.

## Notification integration

`NotificationListener` consumes available, activated, and completed events. It resolves the campaign ID through `CampaignRepository`, falls back to the ID when no usable display name exists, and delegates Kyori component creation to the notification subsystem.

This keeps lifecycle events stable and language-neutral. Display names and formatting remain presentation concerns.

## Why events are used

Campaign lifecycle should not depend directly on menus, notification queues, or debug output. Events allow those consumers to react without entering the transition service.

The trade-off is synchronous subscriber cost and implicit call chains. Subscribers should remain small, and any future asynchronous publisher must explicitly manage thread affinity.
