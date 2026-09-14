# Progress Concurrency

> Part of the [Progress System](README.md). See also: [backend.md](backend.md), [persistence.md](persistence.md).

## 1. Execution Contexts

The Progress System has several asynchronous boundaries:

| Operation | Execution context | Notes |
|---|---|---|
| Gameplay progress mutation | Posting thread via listener | Synchronous cache mutation |
| Join-time load | `progressExecutor` | Async; introduces join race window |
| Leave-time save/unload | `progressExecutor` | Async; partial recovery path |
| Autosave | Quest scheduler pool | Periodic batch persistence |

The confirmed concurrency model is:

* gameplay updates mutate the cache synchronously (see [backend.md § handleProgress](backend.md#33-handleprogress)),
* persistence operations are asynchronous or scheduler-driven (see [persistence.md](persistence.md)),
* presentation reads are performed synchronously on the Bukkit main thread (see [presentation.md](presentation.md)).

Because of this, the architecture relies on:

* cache as primary runtime state,
* autosave for periodic durability,
* leave-time save for final recovery,
* lifecycle deletion to remove stale progress rows.

---

## 2. Join Race

Because join-time loading is asynchronous:

```
Player joins
        │
        ├── Gameplay events may arrive immediately
        │
        └── Cache load from DAO completes later
```

there is a window in which runtime state and persisted state are not yet aligned.

This is described from the persistence side in [persistence.md § Load on Join](persistence.md#4-load-on-join).

---

## 3. Cache Mutation vs Autosave

Gameplay mutation (`handleProgress`) happens synchronously on the posting thread and writes only to the in-memory `QuestProgressCache`. Autosave runs independently on the quest scheduler pool, on a fixed 5-minute interval, and persists whatever is currently in the cache at that moment.

This means:

* recent progress updates may exist only in memory until the next autosave tick, a leave event, or a lifecycle deletion occurs (see [persistence.md § No Direct DB Write During Normal Progress Updates](persistence.md#no-direct-db-write-during-normal-progress-updates)),
* there is no confirmed formal synchronization tying a specific gameplay mutation to a specific autosave cycle.

---

## 4. QuestReady / Delete Race

`QuestReadyEvent` is posted by Progress from within `handleProgress` on a completion transition (posting thread), and is consumed by the lifecycle boundary, which may in turn call `deleteProgress` (see [events.md § Lifecycle Boundary](events.md#31-lifecycle-boundary)).

`deleteProgress` removes cache state and deletes DB rows for that quest. Because event publication and the resulting lifecycle-driven deletion are not confirmed to be strictly synchronous with respect to other cache accesses (e.g. concurrent GUI/sidebar reads, or a concurrent autosave batch), this handoff is a potential source of races between "progress just completed" reads/writes and "progress being deleted" operations. The source analysis does not confirm additional synchronization beyond the sequence described in [backend.md § deleteProgress](backend.md#32-deleteprogress).

---

## 5. Known Concurrency Risks

* **Asynchronous persistence boundary.** Progress state is mutated and read synchronously on the Bukkit main thread, while persistence operations may execute asynchronously or through scheduled tasks. Persistence must therefore not expose partially updated state or mutate the live cache from an asynchronous context (see [backend.md § Runtime State](backend.md#4-runtime-state-questprogresscache) and [persistence.md](persistence.md)).
* **Join-time race**, as described above. A player may trigger progress-relevant gameplay before their persisted progress state has finished loading. Such events must not be interpreted as an empty progress state.
* **Possible loss of recent in-memory updates** if autosave or leave persistence does not occur before state is discarded (e.g. process crash between mutation and the next persistence boundary).

These are architectural constraints identified by the source analysis rather than implementation defects to be assumed without verification.