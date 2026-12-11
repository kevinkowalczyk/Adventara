# Concurrency and Consistency

> Part of the [Quest Progress documentation](index.md).

## Execution contexts

Normal quest progress is driven by Bukkit gameplay in the owning Folia player/entity or
region context. Database loads and saves run on the shared database worker. greenrobot handlers
use `ThreadMode.POSTING`: every subscriber executes on its publisher's thread, and
concurrent publishers can enter the same listener simultaneously.

The event transport does not serialize player state or establish region ownership.
Gameplay producers retain the owning context; caches and mutable progress snapshots
protect their existing asynchronous persistence boundaries. An asynchronous producer
must explicitly coordinate updates for the same player.

## Tracker-level consistency

`QuestProgress` synchronizes scalar counter reads, mutations, milestone updates, completion checks, and snapshot creation. Persistence obtains immutable `ProgressSnapshot` values before performing database work. The convenience `asMap()` copy uses the same lock and is safe for presentation readers; asynchronous persistence uses the complete snapshot.

This prevents:

- iterating a `HashMap` while a gameplay update mutates it;
- saving a counter from one logical moment and a milestone map from another;
- holding a tracker lock throughout database I/O.

Progress lives in the player's `QuestLog`, and every `QuestLog` method is synchronized, so a status change and its progress change are one atomic step. The `QuestStatusCache` is a `ConcurrentHashMap` of logs keyed by player. Reads from the cache return copies: progress queries return immutable maps, and `progressSnapshot` and `persistenceSnapshot` copy the trackers, so callers never hold a live tracker.

## Dirty-version protocol

A boolean dirty flag is insufficient:

```text
save captures state A
player produces state B
save A finishes and clears dirty
state B is now unscheduled
```

The shared `PlayerDataCache` assigns monotonically increasing dirty versions. A save captures the current version and calls `markClean(player, capturedVersion)` only after all feature saves succeed. The clean operation removes the dirty entry only when its version is unchanged.

```text
capture version 10
        │
        ├─ save snapshots
        │
gameplay marks version 11
        │
markClean(10) does not remove version 11
```

This guarantees that a change concurrent with autosave remains eligible for the next save.

## Login and logout ordering

`PlayerLoadCoordinator` assigns a generation to each login session and serializes queued work per player.

- A prepared load is applied only when its generation is still current.
- A stale load cannot overwrite a newer session.
- Logout save/remove runs after already queued saves.
- Cache removal is skipped when the player has rejoined.
- A failed logout save keeps the cache and dirty state for retry.

These are current guarantees of the shared player-data lifecycle, not open race conditions.

## Event ordering

When the final objective increments, the log moves the quest to `READY` and the service publishes the recorded events synchronously, in this order:

1. milestone event, if a new milestone is reached;
2. progress-updated event;
3. status-updated event for `READY`;
4. quest-ready event.

The log drops the progress of the quest in the same call, so consumers of the events must not expect the progress to be there afterwards. Presentation that needs the last amounts should use the milestone/progress payload.

## Operational constraints

- A process crash can lose changes made after the last successful save. This is the accepted trade-off of cache-first progress.
- Progress changes stay in memory until the next player save. The save deletes the stored rows of quests that are no longer active before it writes the active progress, from one snapshot. A quest restarted in the meantime is written again with its new progress, so a late delete cannot remove it.
- Event producers outside Bukkit must deliberately choose their execution context. The event bus itself provides no main-thread guarantee.
- Quest definitions must be synchronized before progress persistence. Missing and deprecated definitions are intentionally skipped rather than producing invalid foreign-key data.
