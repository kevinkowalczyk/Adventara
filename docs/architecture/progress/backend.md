# Backend and Domain Model

> Part of the [Quest Progress documentation](index.md).

## `QuestProgress`

`QuestProgress` is the mutable runtime state of one quest for one player. It contains two maps keyed by objective key:

```text
QuestProgress
├── progress:   objective key -> current amount
└── milestones: objective key -> highest announced milestone
```

The tracker owns mutable maps assembled by its service or DAO. Callers receive scalar values, immutable map copies, or immutable persistence snapshots rather than direct structural access to those maps.

Mutation, scalar reads, completion checks, and snapshot creation are synchronized. This matters because gameplay updates the object in its originating region/entity context while persistence may snapshot it on a database executor. A save consequently observes a coherent pair of progress and milestone maps rather than a partially updated `HashMap`. `asMap()` is intended for presentation reads; asynchronous persistence uses `snapshot()`.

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

`ProgressMileStoneChecker` maps an objective percentage to the highest relevant milestone:

| Milestone        | Threshold | Minimum objective size |
|------------------|----------:|-----------------------:|
| `QUARTER`        |       25% |                     20 |
| `HALF`           |       50% |                      8 |
| `THREE_QUARTERS` |       75% |                     20 |
| `DONE`           |      100% |         any valid size |

Small objectives intentionally skip intermediate notifications. A three-step objective should not announce several percentage milestones in rapid succession. The stored milestone prevents the same or an older threshold from being published repeatedly.

Quest validation is expected to reject non-positive required amounts; the milestone calculation assumes that invariant.

## `QuestProgressService`

The service is the public use-case boundary.

### Creating progress

`createProgress(player, questKey)` retrieves the quest definition and creates zero-valued counters with `NONE` milestones for all objectives. `QuestLifecycleServiceImpl` calls it after changing an `UNLOCKED` quest to `ACTIVE`.

The cache insertion marks aggregate player data dirty. The new tracker is saved by the next autosave or logout save.

### Handling progress

The action-specific progress methods iterate over the player's cached trackers. For each tracker it:

1. resolves the current quest definition;
2. records whether the quest was already complete;
3. increments matching objectives;
4. evaluates milestones for every objective;
5. marks player data dirty if a counter or milestone changed;
6. publishes `ProgressUpdatedEvent` when a counter changed;
7. publishes `QuestReadyEvent` only on the incomplete-to-complete transition.

If a cached tracker references a definition that no longer exists, it is skipped and logged. This defensive check prevents stale data from crashing unrelated gameplay. Definition cleanup and deprecation policy remain the responsibility of quest-definition synchronization.

### Reading progress

- `getTracker` returns an optional tracker for one quest.
- `getProgress` returns an immutable objective map, or an empty map when no tracker exists.
- `getQuestProgress` returns an immutable quest-to-tracker map, or an empty map for an uncached player.

An absent tracker is therefore a defined state, not `null`.

### Deleting progress

`deleteProgress` removes the tracker from the cache and deletes its database rows. The lifecycle invokes it when an active quest becomes `READY`.

The immediate delete prevents a later load from restoring obsolete active progress. Unlike ordinary increments, this path performs database work directly and must therefore remain infrequent. It is a lifecycle operation, not a hot gameplay operation.

## Cache design

`QuestProgressCacheImpl` uses concurrent maps at both player and quest level:

```text
UUID -> quest key -> QuestProgress
```

- `put` is a gameplay change and marks the player dirty.
- `putAll` replaces one player's state without marking it dirty; it is the load path.
- `remove` unloads all progress for one player.
- `removeProgress` removes one lifecycle-owned tracker.
- collection reads return unmodifiable map copies.

The cache delegates dirty tracking to the shared `PlayerDataCache`. Progress does not maintain an independent dirty-player set, which avoids conflicting save decisions across status, skills, campaigns, and exploration.
