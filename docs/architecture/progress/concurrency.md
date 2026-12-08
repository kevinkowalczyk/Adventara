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

The outer cache and each player's quest map are `ConcurrentHashMap` instances. Collection reads return unmodifiable copies, so callers cannot structurally mutate the cache without using its API.

Nested-map writes execute inside an outer player `compute` operation, which serializes them with cache removal and replacement. Bulk cache reads copy both map levels; the `QuestProgress` values remain synchronized domain objects rather than immutable value snapshots.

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

When the final objective increments, the service publishes events synchronously. The typical order is:

1. milestone event, if a new milestone is reached;
2. progress-updated event;
3. quest-ready event;
4. lifecycle changes status to `READY` and removes progress.

Consumers of `QuestReadyEvent` must not assume that the tracker will remain available after the event chain returns. Presentation that needs the last amounts should use the milestone/progress payload or render before relying on the removed tracker.

## Operational constraints

- A process crash can lose changes made after the last successful save. This is the accepted trade-off of cache-first progress.
- `stopTracking` removes the cached tracker and only marks its rows for deletion. The next player save deletes them before writing current trackers, so the posting thread never blocks on the database and a quest restarted in the meantime cannot lose its new progress to a late delete.
- Event producers outside Bukkit must deliberately choose their execution context. The event bus itself provides no main-thread guarantee.
- Quest definitions must be synchronized before progress persistence. Missing and deprecated definitions are intentionally skipped rather than producing invalid foreign-key data.
