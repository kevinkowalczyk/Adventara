# Backend and Domain Model

> Part of the [Quest Progress documentation](index.md).

## `QuestProgress`

`QuestProgress` is the mutable runtime state of one quest for one player. It contains two maps keyed by `ObjectiveKey`:

```text
QuestProgress
├── progress:   ObjectiveKey -> current amount
└── milestones: ObjectiveKey -> highest announced milestone
```

The tracker owns mutable maps assembled by its service or DAO. Callers receive scalar values, immutable map copies, or immutable persistence snapshots rather than direct structural access to those maps.

Mutation, scalar reads, completion checks, and snapshot creation are synchronized. This matters because gameplay updates the object in its originating region/entity context while persistence may snapshot it on the database worker. A save consequently observes a coherent pair of progress and milestone maps rather than a partially updated `HashMap`. `asMap()` is intended for presentation reads; asynchronous persistence uses `snapshot()`.

`registerBlockBreak`, `registerEntityKill` and `registerStructureDiscovery` increment
matching incomplete objectives once, capped at the required amount. Matching uses
neutral source keys, captured tag membership and supported structure types. Exact
and tagged block objectives share one traversal; no semantic alias lookup occurs.

## `ProgressSnapshot`

`ProgressSnapshot` is an immutable record containing copied progress and milestone maps. Persistence accepts this value instead of the mutable tracker.

This separation is intentional:

- the cache keeps an efficient mutable aggregate during gameplay;
- asynchronous code receives a stable value;
- DAO code cannot mutate live gameplay state.

The cost is one small allocation and two map copies per tracker during a save. Quest objective lists are small, so this is preferable to holding a lock during database work.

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
| `QuestProgressStore` | outbound | implemented by `QuestProgressCache` |

`quest.application.service.QuestProgressService` implements both inbound ports. The
lifecycle additionally uses its `startTracking` and `stopTracking` methods, which are
not part of any port.

### Creating progress

`startTracking(player, questId)` retrieves the quest definition and creates zero-valued counters with `NONE` milestones for all objectives. The lifecycle calls it after changing an `UNLOCKED` quest to `ACTIVE`. Unknown quests are ignored.

The store insertion marks aggregate player data dirty. The new tracker is saved by the next autosave or logout save.

### Handling progress

The recorder methods (`onBlockBreak`, `onEntityKill`, `onStructureDiscovery`) iterate over the player's cached trackers; `addDeliveryProgress` updates one delivery objective. For each tracker the service:

1. resolves the current quest definition;
2. records whether the quest was already complete;
3. increments matching objectives;
4. evaluates milestones for every objective;
5. marks player data dirty if a counter or milestone changed;
6. publishes `ProgressUpdatedEvent` when a counter changed;
7. publishes `QuestReadyEvent` only on the incomplete-to-complete transition.

If a cached tracker references a definition that no longer exists, it is skipped and logged. This defensive check prevents stale data from crashing unrelated gameplay. Definition cleanup and deprecation policy remain the responsibility of quest-definition synchronization.

### Reading progress

- `currentProgress` returns one objective count, or zero when nothing is tracked.
- `progressOf` returns an immutable objective map, or an empty map when no tracker exists.
- `allProgressOf` returns a `PlayerQuestProgress` snapshot of every tracked quest of the player; its trackers are independent copies.

Callers never receive the live `QuestProgress` tracker, so presentation and other features cannot mutate gameplay state. An absent tracker is a defined state, not `null`.

### Deleting progress

`stopTracking` removes the tracker from the store and marks the quest as a pending removal; the player becomes dirty. The lifecycle invokes it when an active quest becomes `READY`.

`QuestProgressPersistenceService.savePlayer` first deletes the rows of all pending removals and then writes the current trackers, in the same call. A quest that was reset and accepted again before the save is therefore deleted and immediately re-inserted with its new progress; an independent asynchronous delete could otherwise run after the new rows were saved and remove them. Pending removals are only forgotten after a successful save and are dropped when the player is unloaded. Until the next save the database keeps the old rows, which matches the status, since the `READY` status is also persisted by that save.

## Cache design

`QuestProgressCache` implements `QuestProgressStore` and uses concurrent maps at both player and quest level:

```text
UUID -> quest key -> QuestProgress
```

- `put` is a gameplay change and marks the player dirty.
- `putAll(PlayerQuestProgress)` replaces one player's state without marking it dirty; it is the load path.
- `remove` unloads all progress for one player and returns it as a `PlayerQuestProgress`.
- `removeProgress` removes one lifecycle-owned tracker, records it as a pending removal for the next save and marks the player dirty.
- collection reads return unmodifiable map copies.

The cache delegates dirty tracking to the shared `PlayerDataCache`. Progress does not maintain an independent dirty-player set, which avoids conflicting save decisions across status, skills, campaigns, and exploration.
