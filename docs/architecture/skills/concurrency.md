# Concurrency and Runtime State

> Part of the [Skills System documentation](index.md).

## Execution contexts

greenrobot `EventBus` subscribers inherit the publisher's thread; Folia has multiple
player/region contexts. Native `POSTING` handlers may run concurrently when events are
published on different threads; there is no transport-level handler lock. Passive ability selection uses immutable definitions and
can run on the publishing thread. Its effect adapter always schedules attribute
access on the recipient's entity scheduler. Database loading and saving run on the
shared database worker. Other Bukkit-facing subscribers still require their own
context handling.

The important concurrency boundary is therefore mutable cached `Skill` state versus asynchronous persistence.

## Snapshot synchronization

`Skill.addExperience`, `Skill.setLevel`, and `Skill.snapshot` synchronize on the same entity instance. A persistence snapshot cannot observe the level after an increment with the experience value from before it.

```text
owning gameplay context        database worker
-----------------------        --------------------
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

`SkillStore.getOrCreate` creates a missing skill atomically in the player's map, so two simultaneous first XP awards share one `Skill` instead of the later one replacing the earlier gain. Only the call that created the skill marks the player dirty.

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

Expired entries remain in their maps until overwritten or until the player's state is dropped. `AbilityStateCleanupListener` schedules that removal when the player leaves, after the longest remaining cooldown or active effect (`AbilityStateRetention.longestRemaining`). A rejoin cancels the pending removal; a callback that was already queued cannot remove state of a newer session. Each store is removed with isolated error handling (`AbilityStateRetention.forget`), and shutdown cancels all pending removals.

## Remaining operational constraints

- An abrupt crash can lose XP newer than the last successful save.
- Mutable field getters on `Skill` are synchronized. Persistence must still use `snapshot()` when level and experience must describe the same moment.
- EventBus does not guarantee the Bukkit thread. Any future asynchronous XP producer must account for Bukkit-facing subscribers.
- Cooldowns and active effects are intentionally not persisted and reset on restart.
