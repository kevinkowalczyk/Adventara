# Quest Status System

The status subsystem stores the lifecycle state of every known quest for each player. It is the authoritative runtime source for whether a quest is locked, available to accept, active, ready to turn in, or completed.

It stores state; it does not decide whether a transition is valid. Transition policy belongs to the quest lifecycle (`QuestTransitions` and the application `QuestLifecycleService`).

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

The status service itself permits assigning any enum value. The lifecycle service enforces the forward transition rules and campaign playability checks.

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
status/
├── enums/          QuestStatus values
├── service/        Status read/write facade
├── cache/          Runtime per-player state
├── database/       jOOQ persistence
└── cache/persistence/
                    Shared PlayerData adapter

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
QuestLifecycleService validates transition (QuestTransitions)
    │
    ▼
QuestStatusWriter.write
    ├─ update cache
    ├─ mark PlayerData dirty
    └─ publish QuestStatusUpdatedEvent
```

## Key design decisions

### Cache-first status reads

Lifecycle, menus, achievements, and trackers read status from memory. This avoids database access in player interactions and rendering.

The trade-off is a durability window until autosave or logout save. Shared dirty-version tracking ensures changes made during a save remain scheduled for the next save.

### Transition policy outside the repository

The cache and DAO are intentionally simple state stores. Quest activation, readiness, and completion combine status with requirements, progress, and campaigns, so those rules live in the orchestrating lifecycle service.

This keeps persistence reusable. Other features only receive the read-only `QuestStatusQuery`; the only way around the lifecycle is the explicit `QuestStatusAdministration` port used by the admin command.

## Documentation map

- [Service, cache, and lifecycle boundary](backend.md)
- [Events and consumers](events.md)
- [Persistence and player-data coordination](persistence.md)
- [Presentation and feature integrations](integration.md)

