# Lifecycle, Tracking, and Quest Scopes

> Part of the [Campaign System documentation](index.md).

## Status transitions

`CampaignLifecycleServiceImpl` is the policy boundary for campaign transitions.

### Unlocking

`unlockEligibleCampaigns(player)` evaluates every campaign currently cached as `LOCKED`. A campaign becomes `AVAILABLE` only when all configured requirements are satisfied. An empty requirement list makes a root campaign immediately eligible.

The method runs after player data has loaded and after another campaign completes. Already available, running, or completed campaigns are not rewritten, which makes repeated evaluation idempotent at the lifecycle level.

### Activation

Only an `AVAILABLE` campaign can be activated. Activation:

1. changes the status to `IN_PROGRESS`;
2. selects the campaign as tracked;
3. publishes `CampaignActivatedEvent`;
4. asks the quest lifecycle to unlock eligible quests from that campaign.

Other in-progress campaigns remain unchanged. This supports parallel story lines while moving the UI focus to the campaign the player just started.

### Selection

`selectCampaign` accepts only an `IN_PROGRESS` campaign. It changes only the tracked campaign and does nothing when the requested campaign is already tracked.

Tracking is intentionally independent of status. It answers “which campaign should the UI emphasize?” rather than “which campaign is allowed to progress?” Only one campaign ID is stored, so two campaigns cannot be tracked simultaneously.

### Completion

Only an `IN_PROGRESS` campaign can complete. Completion:

1. changes its status to `COMPLETED`;
2. clears tracking if this campaign was tracked;
3. publishes `CampaignCompletedEvent`;
4. re-evaluates all locked campaigns.

The completion listener invokes this transition only when the completed quest is the campaign's configured `finalQuest`. Other unfinished quests in that campaign no longer determine campaign state and remain governed by their own quest statuses.

## Quest playability

`CampaignService.getPlayableQuestNames(player)` returns:

```text
all standalone quests
        +
quests from every IN_PROGRESS campaign
```

The quest lifecycle uses this set when globally unlocking or completing quests. Therefore:

- quests in `LOCKED`, `AVAILABLE`, or `COMPLETED` campaigns are not campaign-playable;
- quests in any in-progress campaign can progress and complete;
- the tracked selection does not restrict gameplay;
- standalone quests remain independent of campaigns.

## Presentation scopes

`campaign.application.port.PlayerQuestScopeService` is the reused outgoing
scope-query contract. Its existing infrastructure implementation exposes several
deliberate views:

| Scope            | Included quests                            |
|------------------|--------------------------------------------|
| current          | standalone plus tracked campaign           |
| tracked campaign | tracked campaign only                      |
| all active       | standalone plus every in-progress campaign |
| standalone       | standalone only                            |

This separates gameplay eligibility from display focus. A menu can stay concise without silently pausing background campaign progress.

`CampaignQuestViewService` provides a read-only list of quest definitions and statuses for the tracked campaign. It does not mutate status or tracking.

## Newly added definitions

After persisted player data loads, `PlayerDataLoader` compares cached campaign IDs with the current repository. Missing campaign definitions are inserted with `LOCKED` status, then eligibility is evaluated in the player's owning execution context through
`PlatformTaskScheduler.executeForPlayer(...)`. See [platform execution contexts](../execution-contexts.md).

This supports adding campaigns between server versions without resetting existing player progress. Existing statuses are preserved because cache initialization uses put-if-absent semantics and database inserts use conflict-do-nothing semantics.

Guidance can distinguish pending data from completed initialization through
[player data readiness](../playerdata/readiness.md). Readiness requires both the
campaign and quest unlock checks to finish for the current login generation.
