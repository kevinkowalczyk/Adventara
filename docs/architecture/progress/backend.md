# Backend and Domain Model

> Part of the [Quest Progress documentation](index.md).

## `QuestProgress`

`QuestProgress` is the mutable runtime state of one quest for one player. It contains two maps keyed by `ObjectiveKey`:

```text
QuestProgress
├── progress:   ObjectiveKey -> current amount
└── milestones: ObjectiveKey -> highest announced milestone
```

A missing objective counts as zero. The tracker owns mutable maps assembled by the log or the DAO. Callers receive scalar values, immutable map copies, or immutable persistence snapshots rather than direct structural access to those maps.

Mutation, scalar reads, completion checks, and snapshot creation are synchronized. A save observes a coherent pair of progress and milestone maps rather than a partially updated `HashMap`. `asMap()` is intended for presentation reads; asynchronous persistence uses `snapshot()`.

`registerBlockBreak`, `registerEntityKill` and `registerStructureDiscovery` increment matching incomplete objectives once, capped at the required amount. Matching uses neutral source keys, captured tag membership and supported structure types. Exact and tagged block objectives share one traversal; no semantic alias lookup occurs.

## Where progress lives: `QuestLog`

Progress is owned by the per-player `QuestLog` aggregate, next to the statuses. The rule is simple: progress exists for a quest exactly while its status is `ACTIVE`.

- Activation (`UNLOCKED -> ACTIVE`) creates zeroed progress for every objective of the quest, before the activation events are published.
- An admin override to `ACTIVE` creates fresh zeroed progress. An override to any other status drops the progress.
- When the last objective of an active quest is done, the log moves the quest to `READY` in the same call and drops its progress.
- Restoring a log from storage drops the progress of quests that are not active, and gives an active quest without stored progress empty progress.

The log knows no catalog. The application passes in the quest definitions it needs, so the rules stay in the domain:

| Log method | Used for |
| --- | --- |
| `recordBlockBreak`, `recordEntityKill`, `recordStructureDiscovery` | gameplay facts; quests that are not active are ignored |
| `addDeliveryProgress` | items handed in to an NPC for one objective |
| `progressOf`, `amountOf`, `progressSnapshot` | reads; always copies, never live trackers |
| `persistenceSnapshot` | statuses and progress taken together, for saving |

## Milestone policy

The pure domain rule `MilestonePolicy.reached` maps an objective percentage to the highest relevant milestone:

| Milestone        | Threshold | Minimum objective size |
|------------------|----------:|-----------------------:|
| `QUARTER`        |       25% |                     20 |
| `HALF`           |       50% |                      8 |
| `THREE_QUARTERS` |       75% |                     20 |
| `DONE`           |      100% |         any valid size |

Small objectives intentionally skip intermediate notifications. A three-step objective should not announce several percentage milestones in rapid succession. The stored milestone prevents the same or an older threshold from being published repeatedly.

Quest validation is expected to reject non-positive required amounts; the milestone calculation assumes that invariant.

## Ports and `QuestProgressService`

Progress is exposed through role-specific ports:

| Port | Direction | Callers |
| --- | --- | --- |
| `QuestProgressQuery` | inbound, read-only | delivery, campaign guidance, journal view, sidebar tracker |
| `QuestProgressRecorder` | inbound | progress listeners, delivery |

`quest.application.service.QuestProgressService` implements both inbound ports. It depends on the `QuestLogRepository`, the quest catalog and the event publisher. It has no progress store of its own.

### Handling progress

The recorder methods (`onBlockBreak`, `onEntityKill`, `onStructureDiscovery`) work as follows:

1. find the player's log; a player without a log is ignored;
2. collect the definitions of the log's active quests from the catalog; a quest whose definition no longer exists is logged and skipped;
3. call the matching log method, which updates the objectives, records milestones and progress changes, and moves completed quests to `READY`;
4. mark the player dirty if the log reports a change;
5. publish the events the log recorded, in the order it recorded them.

`addDeliveryProgress` resolves the quest definition, calls `addDeliveryProgress` on the log, and publishes the same way.

The event order for one call is milestones, then `ProgressUpdatedEvent`, then `QuestStatusUpdatedEvent(READY)`, then `QuestReadyEvent`. The defensive catalog check keeps stale data from crashing unrelated gameplay. Definition cleanup and deprecation policy remain the responsibility of quest-definition synchronization.

### Reading progress

- `currentProgress` returns one objective count, or zero when nothing is tracked.
- `progressOf` returns an immutable objective map, or an empty map when the quest is not active.
- `allProgressOf` returns a `PlayerQuestProgress` snapshot of every active quest of the player; its trackers are independent copies.

Callers never receive the live `QuestProgress` tracker, so presentation and other features cannot mutate gameplay state. An absent tracker is a defined state, not `null`.

## Cache and persistence

Progress is not cached on its own. It is part of the `QuestLog` held by `QuestStatusCache`, one log per loaded player. Marking the player dirty goes through `QuestLogRepository.changed`, which delegates to the shared `PlayerDataCache`, so progress does not keep an independent dirty-player set.

Saving takes one `persistenceSnapshot()` of the log, so the statuses and the progress written together describe the same moment. The details are in [persistence](persistence.md).
