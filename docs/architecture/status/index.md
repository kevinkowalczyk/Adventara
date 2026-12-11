# Quest Status System

The status subsystem stores the lifecycle state of every known quest for each player. It is the authoritative runtime source for whether a quest is locked, available to accept, active, ready to turn in, or completed.

It stores state and holds the status-level transition rules in the `QuestLog` aggregate, one per player. The application `QuestLifecycleService` decides when a transition is wanted, because requirements, catalog and campaign scope are outside the log.

## Status model

```text
LOCKED ── requirements met ──► UNLOCKED
                                  │
                                  │ player accepts
                                  ▼
                               ACTIVE
                                  │
                                  │ objectives complete
                                  ▼
                                READY
                                  │
                                  │ player turns in
                                  ▼
                              COMPLETED
```

`QuestLog` enforces the forward transition rules: a transition that is not allowed returns `false`, changes nothing and records no event. The lifecycle service checks requirements and campaign playability before asking the log. Administrative overrides bypass the rules on purpose, through `QuestLog.overrideStatus`.

## Responsibilities

The subsystem owns:

- cached per-player quest statuses;
- initialization of newly introduced playable quests;
- status lookup and filtering;
- status persistence;
- publishing generic status-update events.

It does not own:

- quest definitions and requirements;
- objective progress;
- campaign playability;
- rewards or completion side effects;
- menu and scoreboard layout.

## Package map

```text
domain/log/         QuestLog aggregate: per-player statuses, transitions, pending events
status/
├── enums/          QuestStatus values
├── service/        Status read/write facade
├── cache/          Runtime per-player state (one QuestLog per player)
└── database/       jOOQ persistence

quest/infrastructure/log/persistence/
                    Shared PlayerData adapter (statuses and progress)

events/status/      Quest lifecycle and interaction events
```

## Runtime flow

```text
player login
    │
    ├─ load persisted statuses
    ├─ add newly configured playable quests as LOCKED
    └─ evaluate campaign and quest requirements

gameplay / interaction
    │
    ▼
QuestLifecycleEventListener / feature callers
    │
    ▼
QuestLifecycleService checks requirements and scope
    │
    ▼
QuestLog transition (unlock, activate, complete) or progress recording (ready)
    ├─ update the status and record QuestStatusUpdatedEvent (+ its specific event)
    ├─ QuestLogRepository.changed marks PlayerData dirty
    └─ the service publishes the pulled events in order
```

## Key design decisions

### Cache-first status reads

Lifecycle, menus, achievements, and trackers read status from memory. This avoids database access in player interactions and rendering.

The trade-off is a durability window until autosave or logout save. Shared dirty-version tracking ensures changes made during a save remain scheduled for the next save.

### Transition policy outside the repository

The cache and DAO are intentionally simple state stores. Quest activation, readiness, and completion combine status with requirements, progress, and campaigns, so those rules live in the orchestrating lifecycle service.

This keeps persistence reusable. Other features only receive the read-only `QuestStatusQuery`; the only way around the lifecycle is the explicit `QuestStatusAdministration` port used by the admin command, which calls `QuestLog.overrideStatus`.

### One aggregate per player

`QuestLog` keeps the statuses of one player together with the events its transitions record. Each transition is a `synchronized` method that returns whether it applied; the event is recorded only when it did. The services pull the events and publish them at the point the old code published them, so listeners see the same order and side effects. `QuestLog` knows nothing about quest definitions, requirements, campaigns or progress.

## Documentation map

- [Service, cache, and lifecycle boundary](backend.md)
- [Events and consumers](events.md)
- [Persistence and player-data coordination](persistence.md)
- [Presentation and feature integrations](integration.md)

