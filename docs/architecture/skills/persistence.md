# Skill Persistence

> Part of the [Skill Progress System](README.md). See also: [backend.md](backend.md), [events.md](events.md), [concurrency.md](concurrency.md).

## 1. Responsibility

Skill persistence is separate from gameplay mutation.

The normal skill update path does not write directly to the database. Instead, skill state is persisted through explicit lifecycle points:

* player join load,
* periodic autosave,
* player leave save/unload.

The runtime representation of skills is held in `SkillCache`, while database access is handled by the persistence layer.

## 2. Persistence Components

| Component                                                 | Responsibility                                                                                                                                            |
| --------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `SkillPersistenceService` / `SkillPersistenceServiceImpl` | Coordinates cache-to-DAO operations. Bridges the `SkillCache` and `SkillsDao`; handles load, save, batch autosave, and unload operations.                 |
| `SkillsDao`                                               | Synchronous DAO used by the persistence lifecycle to load and persist skill state.                                                                        |
| `AsyncSkillsDao`                                          | Separate `CompletableFuture`-based DAO for asynchronous skill persistence operations. It is not used by the join/leave/autosave lifecycle described here. |
| `SkillsCacheLoader`                                       | Loads persisted skills into the cache when a player joins.                                                                                                |
| `SkillsCacheUnloader`                                     | Saves and unloads skill state when a player leaves.                                                                                                       |
| `SkillsAutosaveTask`                                      | Periodically persists all cached skill state.                                                                                                             |

## 3. `SkillsDao` Responsibilities

`SkillPersistenceService` uses the synchronous `SkillsDao` for all persistence
lifecycle operations.

The DAO provides:

* loading all skills for a player,
* loading a single skill,
* saving a player's skills.

The lifecycle persistence path uses the synchronous `SkillsDao`:

```
                    SkillPersistenceService
                       /              \
                      ▼                ▼
               SkillCache          SkillsDao
                                      │
                                      ▼
                                  Database
```

`SkillsDao` performs blocking database operations. These operations are invoked from the dedicated skill persistence execution contexts rather than from the main gameplay thread.

### 3.1 Load Semantics

`getSkills(player)` loads the persisted skills for a player and returns them indexed by `SkillType`.

The loaded state is then placed into `SkillCache` by `SkillPersistenceService.loadPlayer(...)`.

### 3.2 Save Semantics

`saveSkills(player, skills)` persists the current set of skills for a player.

`SkillPersistenceService.savePlayer(...)` only persists a player that is currently present in the cache. If no cached state exists for the player, the operation is a no-op.

`SkillPersistenceService.saveAll()` iterates over all currently cached players and persists their skill state.

## 4. Load on Join

When a player joins:

```
PlayerJoinedEvent
        │
        ▼
SkillsCacheLoader
        │
        ├── async → skillExecutor
        ▼
SkillPersistenceService        
        │
        ├── Load skills from SkillsDao
        │
        └── Put loaded state into SkillCache
```

The load operation is dispatched asynchronously onto the `skillExecutor`.

Because loading occurs asynchronously after the join event, there is a window in which the player's persisted skill state
may not yet be present in the runtime cache. See [concurrency.md § Join Race](concurrency.md#2-join-race).

## 5. Save on Leave

When a player leaves:

```
PlayerLeftEvent
        │
        ▼
SkillsCacheUnloader
        │
        │ async → skillExecutor
        ▼
SkillPersistenceService
        │
        ├── Save cached skill state through SkillsDao
        │
        └── Unload state from SkillCache        
```

The save and unload operations are executed as part of the same task on the `skillExecutor`, ensuring that the player is
unloaded only after the save operation completes.

This path provides a final persistence opportunity for skill updates that were not captured by an earlier autosave.

## 6. Autosave

A scheduled task periodically persists all cached skills:

```
SkillsAutosaveTask
        │
        ▼ fixedRate = 5 minutes
SkillPersistenceService.saveAll
        │
        ▼
    SkillsDao
        │
        ▼
    Database
```

The autosave runs periodically through Spring's `@Scheduled` mechanism and is separate from the `skillExecutor`.

## 7. Executors

Persistence-related operations run on two distinct execution contexts:

| Operation              | Execution context                                          |
| ---------------------- | ---------------------------------------------------------- |
| Join-time load         | `skillExecutor` (async)                                    |
| Leave-time save/unload | `skillExecutor` (async)                                    |
| Autosave               | Spring scheduler thread (periodic, fixed rate = 5 minutes) |

See [concurrency.md](concurrency.md) for the full execution-context table, including the synchronous gameplay-mutation path and other skill-related operations.

## 8. Persistence Lifecycle Summary

```
    SkillCache
        │
        ├── Autosave (periodic)
        │
        └── Leave save/unload
                │
                ▼
             Database
```

Unlike quest progress, skills have no lifecycle-driven deletion path.

Skill state remains associated with the player independently of quest or other gameplay lifecycle state. Persistence 
therefore consists of loading, saving, and unloading the player's skill state rather than deleting individual skill 
records as part of gameplay state transitions.

## 9. Known Limitations and Uncertainties

### No Direct DB Write During Normal Skill Updates

Confirmed architectural behavior:

* normal skill progression mutates cached skill state only,
* persistence occurs through join loading, autosave, or leave-save.

This means recent skill XP or level changes may exist only in memory until one of those persistence boundaries executes.

### No Skill Deletion Lifecycle

There is no equivalent to Progress's quest-state deletion path.

Skills are persisted independently of quest lifecycle state and are not removed from persistence when a quest or other 
gameplay state changes.

### `SkillsDao` and `AsyncSkillsDao`

Two DAO interfaces exist for skill persistence:

* `SkillsDao` provides synchronous persistence operations and is used by the lifecycle persistence service.
* `AsyncSkillsDao` provides `CompletableFuture`-based operations.

`AsyncSkillsDao` is an asynchronous wrapper around `SkillsDao`.

Conceptually:
```
AsyncSkillsDao
       │
       ▼
AsyncSkillsDaoImpl
       │
       ├── async → skillExecutor
       │
       ▼
   SkillsDao
       │
       ▼
   Database
```

The wrapper provides `CompletableFuture`-based variants for:

* loading all skills for a player,
* loading a single skill,
* saving a player's skills.

The lifecycle persistence described in this document uses `SkillsDao` directly through `SkillPersistenceService`. 
`AsyncSkillsDao` is a separate asynchronous access layer over the same synchronous DAO rather than an independent 
persistence implementation.