# Progress Persistence

> Part of the [Progress System](README.md). See also: [backend.md](backend.md), [events.md](events.md), [concurrency.md](concurrency.md).

## 1. Responsibility

Progress persistence is separate from gameplay mutation.

The normal update path does not write directly to the database. Instead, progress state is persisted through explicit lifecycle points:

* player join load,
* periodic autosave,
* player leave save/unload,
* deletion when a quest leaves active state.

## 2. Persistence Components

| Component | Responsibility |
|---|---|
| `PersistenceService` | Coordinates cache-to-DAO operations. Bridges the cache and DAO layer; handles load, save, batch autosave, and unload operations. |
| `QuestProgressDaoJooqImpl` | jOOQ implementation for reading, upserting, and deleting progress rows. |
| `QuestProgressCacheLoader` | Loads persisted progress into the cache when a player joins. |
| `QuestProgressUnloader` | Saves and unloads progress state when a player leaves. |
| `QuestProgressAutosaveTask` | Periodically persists all cached progress state. |

## 3. `QuestProgressDao` Responsibilities

The jOOQ DAO provides:

* active quest progress retrieval for a player,
* upsert of current progress and milestone,
* deletion of progress rows,
* test-only single-quest getter usage in production contexts.

### 3.1 Upsert Semantics

The upsert operation is valid because the persistence model supports unique identification of progress rows through the confirmed composite primary key and redundant unique index.

Conceptually:

```
QuestProgressCache
        │
        ▼
PersistenceService
        │
        ▼
QuestProgressDaoJooqImpl
        │
        ├── getActiveQuestProgress(player)
        ├── upsert(current_progress, milestone)
        └── removeProgress(...)
        │
        ▼
Database
```

### 3.2 Delete Semantics

Deletion of progress rows happens via `QuestProgressDaoJooqImpl.removeProgress(...)`, invoked from `QuestProgressService.deleteProgress` when a quest leaves the active state (see [backend.md § deleteProgress](backend.md#32-deleteprogress)).

```
Quest leaves ACTIVE
        │
        ▼
Lifecycle calls deleteProgress
        │
        ├── Remove from QuestProgressCache
        │
        └── Delete DB rows for that quest
```

## 4. Load on Join

When a player joins:

```
PlayerJoinedEvent
        │
        ▼
QuestProgressCacheLoader
        │
        ├── Load progress from DAO asynchronously
        │
        └── Put loaded state into QuestProgressCache
```

This load is asynchronous on the `progressExecutor`.

Because loading occurs after join, there is a window in which runtime cache state may not yet reflect persisted state. See [concurrency.md § Join Race](concurrency.md#2-join-race).

## 5. Save on Leave

When a player leaves:

```
PlayerLeftEvent
        │
        ▼
QuestProgressUnloader
        │
        ├── Save cached progress asynchronously
        │
        └── Unload state from cache
```

This path provides partial recovery for updates that were not captured by autosave.

It is asynchronous on the `progressExecutor`.

## 6. Autosave

A scheduled task periodically persists all cached progress:

```
QuestProgressAutosaveTask
        │
        ▼ fixedRate = 5 minutes
PersistenceService.saveAll
        │
        ▼
DAO batch upsert
        │
        ▼
Database
```

The autosave runs on the quest scheduler thread pool, not on the `progressExecutor`.

## 7. Executors

Persistence-related operations run on two distinct execution contexts:

| Operation | Execution context |
|---|---|
| Join-time load | `progressExecutor` (async) |
| Leave-time save/unload | `progressExecutor` (async) |
| Autosave | Quest scheduler thread pool (periodic, fixed rate = 5 minutes) |

See [concurrency.md](concurrency.md) for the full execution-context table, including the synchronous gameplay-mutation path.

## 8. Persistence Lifecycle Summary

```
QuestProgressCache
        │
        ├── Autosave (periodic)
        │
        ├── Leave save/unload
        │
        └── Lifecycle deletion on READY
                │
                ▼
             Database
```

## 9. Known Limitations and Uncertainties

### No Direct DB Write During Normal Progress Updates

Confirmed architectural behavior:

* `handleProgress` mutates cache state only,
* persistence occurs through autosave, leave, or lifecycle deletion paths.

This means recent progress updates may exist only in memory until one of those persistence boundaries executes.

### Missing Progress State Behavior

The behavior when progress state is absent during reads is not fully established by the source.

This documentation does not assume or define a fallback behavior. The confirmed behavior is:

* GUI/sidebar paths read progress state from the cache,
* progress state is created and deleted through lifecycle operations.

Any fallback behavior for missing progress state remains an implementation detail to be verified.