# Progress System

## 1. Responsibility

The **Progress System** is one independent subsystem of the larger Quest System.

Its single responsibility is to track how far a player has progressed through the objectives of an **active quest**, and to make that progress state available to:

* persistence,
* the sidebar presentation,
* the quest GUI,
* milestone notifications.

Concretely, the Progress System:

* holds per-player, per-quest objective counters in memory as its primary runtime state,
* mutates those counters only from gameplay events (`BlockBrokenEvent`, `EntityKillEvent`),
* computes milestone transitions (`NONE → QUARTER → HALF → THREE_QUARTERS → DONE`),
* persists durable snapshots on autosave and player leave,
* deletes progress rows when a quest leaves the active state,
* publishes domain events consumed by presentation and status components.

The Progress System does **not** own:

* the quest state machine,
* quest status caching,
* sidebar pinning decisions,
* rewards,
* skills,
* UI elements unrelated to objective progress.

Those are external subsystems or shared components that interact with Progress at defined boundaries.

---

## 2. Scope and Non-Goals

This documentation set describes the **Progress System** only.

It covers:

* the backend/domain/persistence side of Progress,
* the Minecraft presentation/integration layer through which Progress is exposed to players,
* direct dependencies and integration boundaries,
* relevant interactions with other Quest subsystems.

It does **not** document unrelated Quest functionality in detail.

For shared components, this documentation describes only the Progress-relevant responsibility and explicitly identifies ownership boundaries where a component belongs primarily to another subsystem.

---

## 3. Architecture Overview

The Progress System is split into two main layers:

```
┌─────────────────────────────────────────────┐
│           Minecraft Integration Layer       │
│                                             │
│  Shared gameplay listeners                  │
│  Sidebar tracker                            │
│  Quest GUI objective lore                   │
│  Milestone notifications                     │
│                                             │
│  BlockBrokenEvent / EntityKillEvent         │
│                    │                        │
│                    ▼                        │
└────────────────────┬────────────────────────┘
                     │
                     │ Progress events + cache reads
                     ▼
┌─────────────────────────────────────────────┐
│              Progress Backend               │
│                                             │
│  QuestProgressListener                      │
│  QuestProgressService                       │
│  QuestProgressCache                         │
│  PersistenceService                         │
│  DAO / jOOQ                                 │
│                                             │
│  Primary runtime state:                     │
│  per-player, per-quest objective counters   │
└────────────────────┬────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────┐
│              Persistence Layer              │
│                                             │
│              Database                       │
└─────────────────────────────────────────────┘
```

The backend package `de.htwsaar.stl.questplugin.progress` contains the domain, cache, and persistence components.

Minecraft-facing code is a presentation/integration layer around that backend. 
Some Minecraft components are shared with other subsystems; 
they do not belong to Progress merely because they display or react to progress data.

See [backend.md](backend.md) and [persistence.md](persistence.md) for the full component breakdown of these layers.

---

## 4. Architectural Boundaries

The following boundaries define what crosses into and out of the Progress System.

| Boundary | What crosses it                                                                                                                          | Direction |
|---|------------------------------------------------------------------------------------------------------------------------------------------|---|
| Gameplay → Progress | `BlockBrokenEvent`, `EntityKillEvent`                                                                                                    | Progress receives gameplay events synchronously on the posting thread |
| Progress → Persistence | Load / upsert / delete via DAO                                                                                                           | Asynchronous / scheduler-driven |
| Progress → Presentation | `ProgressUpdatedEvent`, `ObjectiveProgressMilestoneEvent`; progress data requested by the UI                                             | Progress provides updates and data to presentation |
| Lifecycle ↔ Progress | `createProgress` on activation, `deleteProgress` when quest becomes ready; `QuestReadyEvent` posted by Progress on completion transition | Bidirectional |
| Status ↔ Sidebar | Pinning/unpinning is status-driven; only per-objective lines inside a pinned quest are Progress-owned                                    | Shared boundary |

The key architectural rule is:

> Progress owns objective progress state and its presentation data, but it does not own which quests are visible, active, ready, rewarded, or skill-gated.

Details on these boundaries:

* Lifecycle ↔ Progress and event contracts → [events.md](events.md)
* External subsystem interactions (lifecycle, status, skills, rewards) → [events.md § External Subsystem Boundaries](events.md#3-external-subsystem-boundaries)
* Sidebar/GUI/notification ownership splits → [presentation.md](presentation.md)

---

## 5. Documentation

This documentation set is split into the following documents:

* [backend.md](backend.md) — domain components, `QuestProgressService`, `QuestProgressCache`, activation/deletion flow
* [persistence.md](persistence.md) — DAO, schema-level semantics, join/leave/autosave persistence flows
* [presentation.md](presentation.md) — sidebar, quest GUI, and notification integration
* [events.md](events.md) — consumed/published domain events, event flow, external subsystem boundaries
* [concurrency.md](concurrency.md) — execution contexts, known races, and concurrency limitations

---

## 6. Overall Architecture Summary

The Progress System is an event-driven, cache-first subsystem that tracks active quest objective progress and exposes that state through persistence, sidebar rendering, GUI lore, and milestone notifications.

Its core flow is:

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

Its persistence model is:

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

Its presentation model is:

```
Progress state
        │
        ├── Sidebar objective lines
        │
        ├── GUI objective lore
        │
        └── Milestone notifications
```

The defining architectural property of the Progress System is separation from other Quest subsystems:

* it owns **objective progress**,
* it does not own quest lifecycle,
* it does not own status visibility,
* it does not own rewards or skills.

This keeps Progress independently testable and extensible while preserving clear integration boundaries with the rest of
the Quest System.