# Progress Backend

> Part of the [Progress System](README.md). See also: [persistence.md](persistence.md), [events.md](events.md), [concurrency.md](concurrency.md).

## 1. Component Responsibilities

All components in this document belong to the backend/domain side of the Progress System.

| Component | Responsibility |
|---|---|
| `QuestProgressListener` | Subscribes to gameplay events and forwards them into the progress service. |
| `QuestProgressServiceImpl` / `QuestProgressService` | Facade used by production consumers for creating, deleting, updating, and reading quest progress. |
| `QuestProgressCache` | Primary in-memory runtime state holding per-player, per-quest objective counters. |

Persistence-facing components (`PersistenceService`, `QuestProgressDaoJooqImpl`, `QuestProgressCacheLoader`, `QuestProgressUnloader`, `QuestProgressAutosaveTask`) are documented in [persistence.md](persistence.md).

---

## 2. `QuestProgressListener`

The listener is the only gameplay entry point into the Progress System.

It subscribes to:

* `BlockBrokenEvent`,
* `EntityKillEvent`.

For each relevant event, it calls the progress service with the player and target information.

```
Gameplay event
        │
        ▼
QuestProgressListener
        │
        ▼
QuestProgressService.handleProgress(...)
```

This call is synchronous on the posting thread.

The listener does not interpret quest state, rewards, skills, or presentation rules. It only forwards gameplay progress input into the Progress backend.

---

## 3. `QuestProgressService`

The service is the single production entry point for Progress operations.

It exposes:

```
createProgress(...)
deleteProgress(...)
handleProgress(player, target)
getQuestProgress(player)
```

All three production consumer groups use this facade rather than accessing cache or persistence components directly.

### 3.1 `createProgress`

Creates a fresh in-memory progress state for an active quest.

Initial state:

* objective counters at zero,
* milestone set to `NONE`.

This operation is cache-only. The first durable persistence occurs later through autosave or player leave.

It is called by the quest lifecycle when a quest becomes active.

### 3.2 `deleteProgress`

Removes progress state from the cache and deletes corresponding database rows for that quest.

It is called by the quest lifecycle when a quest transitions to ready/completed state.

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

### 3.3 `handleProgress`

Handles gameplay progress input.

The operation:

1. mutates the cached `QuestProgress`,
2. recomputes the milestone,
3. posts progress-related events.

On completion transition it also posts a ready event.

Importantly, this path is **cache-only**. It does not perform a direct database write during normal gameplay updates. See [persistence.md § No Direct DB Write During Normal Progress Updates](persistence.md#no-direct-db-write-during-normal-progress-updates) for the consequences of this.

```
BlockBrokenEvent / EntityKillEvent
        │
        ▼
QuestProgressListener
        │
        ▼
QuestProgressService.handleProgress
        │
        ├── Mutate QuestProgressCache
        │
        ├── Recompute milestone
        │
        ├── Post ObjectiveProgressMilestoneEvent
        │
        └── Post ProgressUpdatedEvent

Completion transition:
        │
        ▼
Post QuestReadyEvent
```

For the full contract of the published events, see [events.md](events.md).

### 3.4 `getQuestProgress(player)`

Returns the full quest-to-progress map for a player by reading from the cache.

This is used as a pull path, especially for GUI rendering (see [presentation.md](presentation.md)).

The source analysis notes an uncertainty about behavior when progress state is missing or absent. This documentation does not assume a specific fallback beyond the confirmed cache-read behavior. See [persistence.md § Missing Progress State Behavior](persistence.md#missing-progress-state-behavior).

---

## 4. Runtime State: `QuestProgressCache`

The `QuestProgressCache` is the primary runtime representation of Progress state.

Conceptually it stores:

```
Player
 │
 └── QuestName
      │
      └── QuestProgress
           ├── objective counters
           └── milestone
```

It uses a concurrent map structure with per-player inner maps.

During normal Bukkit execution, the cache is:

* mutated by gameplay event handlers on the Bukkit main thread,
* read by sidebar rendering on the Bukkit main thread,
* read by GUI interactions on the Bukkit main thread.

Persistence may operate asynchronously or through scheduled tasks and therefore forms the primary execution-context boundary around the cache.

The confirmed architecture does not require synchronization between normal gameplay, sidebar, and GUI access because these operations execute on the Bukkit main thread. Asynchronous persistence operations must not directly mutate live cache state from an asynchronous context.

See [concurrency.md](concurrency.md) for the remaining concurrency and lifecycle considerations.

---

## 5. Activation and Deletion Flow

Progress state is tied to active quests through lifecycle calls:

```
Quest becomes ACTIVE
        │
        ▼
Lifecycle calls createProgress
        │
        ▼
Fresh in-memory progress created

...

Quest leaves ACTIVE / becomes READY
        │
        ▼
Lifecycle calls deleteProgress
        │
        ├── Remove cache state
        │
        └── Delete DB rows for that quest
```

This means Progress does not independently decide when a quest is active or ready. It reacts to lifecycle-driven 
create/delete operations. See [events.md § External Subsystem Boundaries](events.md#3-external-subsystem-boundaries) 
for the full lifecycle seam.