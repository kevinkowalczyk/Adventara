# Lifecycle, Tracking, and Quest Scopes

> Part of the [Campaign System documentation](index.md).

## Status transitions

`campaign.application.service.CampaignLifecycleService` implements the inbound use cases `CampaignInteractionUseCase` (menu interaction), `CampaignCompletionUseCase` (final quest completed) `CampaignUnlockUseCase` (availability after login or completion) and `CampaignUntrackingUseCase` (clear matching selection), like `QuestLifecycleService` in the quest feature. It is the policy boundary for campaign transitions; activation, selection and completion are internal steps reached through these use cases. It works on the outbound `CampaignLogRepository`. The `CampaignLog` decides each transition and records its events; the service saves the log, then publishes those events in the order the log recorded them. Requirements are evaluated by the pure `CampaignRequirementEvaluator`, which the campaign menu reuses to list unmet requirements.

### Unlocking

`unlockEligibleCampaigns(player)` takes every campaign cached as `LOCKED`, in campaign identifier order, and asks the log which of them are eligible. A campaign is eligible only when all configured requirements are satisfied; an empty requirement list makes a root campaign immediately eligible. All requirements are evaluated before anything changes, so a requirement that cannot be evaluated fails the pass and leaves every status unchanged.

Each eligible campaign then becomes `AVAILABLE` on its own: the log records its event, the player is marked dirty, and the event is published before the next campaign changes. A listener of the first event therefore still sees the later campaigns as `LOCKED`. Eligibility is checked against the statuses taken when the pass starts, so a campaign unlocked by the pass does not make its dependents eligible in the same pass.

The method runs after player data has loaded and after another campaign completes. Already available, running, or completed campaigns are not rewritten, which makes repeated evaluation idempotent at the lifecycle level.

### Activation

Only an `AVAILABLE` campaign can be activated. Activation:

1. changes the status to `IN_PROGRESS`;
2. selects the campaign as tracked, both recorded in the log before the event is published;
3. publishes `CampaignActivatedEvent`;
4. asks the quest lifecycle to unlock eligible quests from that campaign.

Other in-progress campaigns remain unchanged. This supports parallel story lines while moving the UI focus to the campaign the player just started.

### Selection

Selection (an interaction with an `IN_PROGRESS` campaign) accepts only an `IN_PROGRESS` campaign. It changes only the tracked campaign and does nothing when the requested campaign is already tracked.

Tracking is intentionally independent of status. It answers “which campaign should the UI emphasize?” rather than “which campaign is allowed to progress?” Only one campaign ID is stored, so two campaigns cannot be tracked simultaneously.

### Untracking

`untrack(player, campaignId)` clears tracking only when that ID is currently selected.
It leaves campaign and quest status unchanged and publishes `CampaignUntrackedEvent` once.
The story-detail toolbar and tracked overview card use this explicit incoming use case.

### Completion

Only an `IN_PROGRESS` campaign can complete. Completion:

1. changes its status to `COMPLETED`;
2. clears tracking if this campaign was tracked;
3. publishes `CampaignCompletedEvent`;
4. re-evaluates all locked campaigns.

`completeCampaignForFinalQuest` invokes this transition only when the completed quest is the campaign's configured `finalQuest`; `CampaignListener` merely forwards `QuestCompletedEvent` to it. Menu interactions are forwarded the same way to `interact`, which activates an available campaign or tracks an in-progress one and ignores other statuses. Other unfinished quests in that campaign no longer determine campaign state and remain governed by their own quest statuses.

## Quest playability

`PlayerQuestScopeQuery.getAllActiveQuestIds(player)` returns:

```text
all standalone quests
        +
quests from every IN_PROGRESS campaign
```

The quest lifecycle reads this set through its outbound `CampaignQuestPlayability` port (adapter: `CampaignQuestPlayabilityAdapter`) when globally unlocking or completing quests. Therefore:

- quests in `LOCKED`, `AVAILABLE`, or `COMPLETED` campaigns are not campaign-playable;
- quests in any in-progress campaign can progress and complete;
- the tracked selection does not restrict gameplay;
- standalone quests remain independent of campaigns.

## Presentation scopes

`campaign.application.port.inbound.PlayerQuestScopeQuery` is the incoming
scope-query contract, implemented by `campaign.application.service.PlayerQuestScopeService`.
It depends only on read ports, never on the lifecycle, so the constructor chain campaign
lifecycle → quest unlock → campaign playability has no Spring bean cycle. It exposes several
deliberate views:

| Scope            | Included quests                            |
|------------------|--------------------------------------------|
| current          | standalone plus tracked campaign           |
| tracked campaign | tracked campaign only                      |
| all active       | standalone plus every in-progress campaign |
| standalone       | standalone only                            |

This separates gameplay eligibility from display focus. A menu can stay concise without silently pausing background campaign progress.

## Newly added definitions

After persisted player data loads, `CampaignPlayerLoadParticipantAdapter` calls `CampaignStatusInitializer.initializeMissing`, which compares cached campaign IDs with the current repository. Missing campaign definitions are inserted through `CampaignStatusRepository` with `LOCKED` status and added to the store without marking the player dirty; persistence failures propagate to the coordinated login. Eligibility is evaluated in the player's owning execution context through
`PlatformTaskScheduler.executeForPlayer(...)`. See [platform execution contexts](../execution-contexts.md).

This supports adding campaigns between server versions without resetting existing player progress. Existing statuses are preserved because cache initialization uses put-if-absent semantics and database inserts use conflict-do-nothing semantics.

Guidance can distinguish pending data from completed initialization through
[player data readiness](../playerdata/readiness.md). Readiness requires both the
campaign and quest unlock checks to finish for the current login generation.
