# Progress Events

> Part of the [Progress System](README.md). See also: [backend.md](backend.md), [presentation.md](presentation.md), [concurrency.md](concurrency.md).

Events are the interface between the Progress System and its neighboring subsystems (gameplay, lifecycle, status, presentation).

## 1. Consumed Events

Progress consumes gameplay events published by shared Minecraft listeners:

| Event | Purpose |
|---|---|
| `BlockBrokenEvent` | Provides block-break progress input for quest objectives. |
| `EntityKillEvent` | Provides entity-kill progress input for quest objectives. |

These events are not owned by Progress. They are published at the gameplay boundary (`BlockBreakListener`, `PlayerKillListener` — see [presentation.md § Gameplay Input Flow](presentation.md#2-gameplay-input-flow-shared-boundary)) and also feed other subsystems such as skills.

```
Shared Minecraft listeners
        │
        ├── BlockBrokenEvent
        │
        └── EntityKillEvent
                │
                ▼
         QuestProgressListener
```

The consuming component is `QuestProgressListener`, documented in [backend.md § QuestProgressListener](backend.md#2-questprogresslistener). It forwards these events synchronously, on the posting thread, into `QuestProgressService.handleProgress`.

---

## 2. Published Events

Progress publishes domain events consumed by presentation and status components:

| Event | Purpose |
|---|---|
| `ProgressUpdatedEvent` | Indicates that progress state has changed. |
| `ObjectiveProgressMilestoneEvent` | Carries milestone information sufficient for notification rendering. |
| `QuestReadyEvent` | Posted on completion transition to trigger ready-state handling in the lifecycle/status boundary. |

The milestone event is designed so that notification components can render from the event payload alone without reading the progress cache (see [presentation.md § Notifications](presentation.md#5-notifications)).

```
handleProgress
        │
        ├── Post ProgressUpdatedEvent
        │
        └── Post ObjectiveProgressMilestoneEvent

Completion transition:
        │
        ▼
Post QuestReadyEvent
```

All three events are posted from `QuestProgressService.handleProgress` (see [backend.md § handleProgress](backend.md#33-handleprogress)).

---

## 3. External Subsystem Boundaries

The following subsystems interact with Progress but are outside its ownership boundary.

| External subsystem | Interaction with Progress |
|---|---|
| Quest lifecycle | Calls `createProgress` on activation and `deleteProgress` when a quest leaves active state; consumes `QuestReadyEvent`. |
| Quest status | Drives sidebar pinning/unpinning based on status events, not directly on progress counters. |
| Skills | Shares gameplay listeners with Progress but owns XP handling, ability resolution, level-ups, and skill requirements. |
| Rewards | Grants rewards on quest completion; does not own objective progress state. |

### 3.1 Lifecycle Boundary

The lifecycle boundary is especially important, since it is bidirectional:

```
QuestLifecycleService
        │
        ├── createProgress on activation ───────► Progress
        │
        ├── deleteProgress when READY ──────────► Progress
        │
        ◄──────────── QuestReadyEvent from Progress
```

This keeps the state machine outside the Progress System while still allowing Progress to signal completion transitions:

* Lifecycle calls **into** Progress (`createProgress`, `deleteProgress`) to drive Progress's cache/DB state (see [backend.md § Activation and Deletion Flow](backend.md#5-activation-and-deletion-flow)).
* Progress calls **out to** Lifecycle by posting `QuestReadyEvent` when an objective set reaches completion, without itself deciding what "ready" means for the quest state machine.

### 3.2 Status Boundary

Sidebar pinning/unpinning is driven by quest status events, not by Progress state. Progress only owns the per-objective lines rendered *inside* an already-pinned quest. See [presentation.md § Sidebar](presentation.md#3-sidebar) for the full ownership split.

### 3.3 Skills Boundary

Skills and Progress share the same gameplay listeners (`BlockBreakListener`, `PlayerKillListener`) and the same underlying events (`BlockBrokenEvent`, `EntityKillEvent`), but Skills owns XP handling, ability resolution, level-ups, and skill requirement display independently of Progress. See [presentation.md § Gameplay Input Flow](presentation.md#2-gameplay-input-flow-shared-boundary).

### 3.4 Rewards Boundary

Rewards are granted in response to QuestCompletedEvent. Progress only signals that a quest is ready by publishing QuestReadyEvent; the lifecycle system handles the subsequent player interaction and emits QuestCompletedEvent. Rewards does not own or read objective progress state directly.

---

## 4. Event Flow Summary

```
Gameplay events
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
        └── Publish progress/milestone/ready events
                │
                ├───────────────┐
                ▼               ▼
         Presentation      Persistence boundaries
```