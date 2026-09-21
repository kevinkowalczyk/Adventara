# Concurrency and Runtime State

> Part of the [Skills System documentation](README.md).

## Execution contexts

Normal XP awards and Bukkit ability behavior run on the main thread. Database loading and saving run on dedicated executors. Guava `EventBus` subscribers inherit the publisher's thread.

The important concurrency boundary is therefore mutable cached `Skill` state versus asynchronous persistence.

## Snapshot synchronization

`Skill.addExperience`, `Skill.setLevel`, and `Skill.snapshot` synchronize on the same entity instance. A persistence snapshot cannot observe the level after an increment with the experience value from before it.

```text
main thread                    persistence executor
-----------                    --------------------
addExperience ── lock Skill
update XP and level
release Skill
                               snapshot ── lock Skill
                               copy level and XP
                               release Skill
                               perform database I/O
```

Database work happens after snapshot creation and does not hold the entity lock.

The cache's concurrent maps protect map structure; entity synchronization protects related mutable fields. Both are necessary because a concurrent collection alone does not make its values immutable.

## Dirty versions

The shared `PlayerDataCache` uses monotonically increasing versions rather than a boolean dirty flag. A save marks only its captured version clean. XP awarded during that save creates a newer version that remains scheduled.

This fixes the former autosave race where a completed older save could incorrectly clear a newer change.

## Session coordination

`PlayerLoadCoordinator` provides current guarantees:

- prepared loads apply only to the current active generation;
- stale login results are discarded;
- operations for one player execute in submission order;
- logout cleanup runs only for the matching inactive session;
- rejoin prevents an older unload from removing current cache state;
- failed saves retain cache and dirty state for retry.

The previous independent skill loader/unloader model is no longer part of the architecture.

## In-memory ability timing

Cooldown and active-effect stores use nested concurrent maps. Entries are immutable timestamp/duration records, so availability checks do not observe partially mutated timing state.

Expired entries currently remain in their maps until overwritten; there is no periodic cleanup or player-leave cleanup. This is a bounded concern only when the active player/ability population is bounded. A long-running server with many unique players may benefit from explicit cleanup later.

## Remaining operational constraints

- An abrupt crash can lose XP newer than the last successful save.
- Lombok field getters on `Skill` are not themselves synchronized; gameplay reads rely on main-thread ownership. Cross-thread persistence must continue to use `snapshot()`.
- EventBus does not guarantee the Bukkit thread. Any future asynchronous XP producer must account for Bukkit-facing subscribers.
- Cooldowns and active effects are intentionally not persisted and reset on restart.
