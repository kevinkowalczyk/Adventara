# Quest Lifecycle

## Responsibility

The `QuestLifecycleService` manages all valid quest state transitions and coordinates
the interaction between the status, progress, and quest services.

## State Transitions

```text
LOCKED
    │
    ▼
UNLOCKED
    │
    ▼
ACTIVE
    │
    ▼
READY
    │
    ▼
COMPLETED
```

## Dependencies

```
QuestLifecycleService
│
├── QuestStatusService
├── QuestProgressService
└── QuestService
└── EventBus
```

## QuestStatusInitializer

### Player Join

```text
PlayerJoinedEvent
        │
        ▼
QuestStatusInitializer
        │
        ├── statusService.loadPlayer(player)
        │        │
        │        └── DB contains no entries
        │
        ├── questService.getAllQuests()
        │
        ├── determine missing Quests
        │        │
        │        └── all Quests are missing
        │
        ├── statusService.addMissingQuests(...)
        │        │
        │        ├── INSERT in Database
        │        └── LOCKED in Cache
        │
        └── lifecycleService.unlockQuests(player)
                 │
                 └── Quests without requirements get UNLOCKED
```

## Events

### Receives

- `QuestInteractionEvent`
- `QuestReadyEvent`

### Publishes (indirectly)

- `QuestStatusUpdatedEvent`

## Example Flow


### Player accepts a quest

```text
QuestInteractionEvent
        │
        ▼
QuestLifecycleService
        │
        ├── Validate current status (must be UNLOCKED)
        ├── Update status → ACTIVE
        └── Create quest progress
```

### Player completes all objectives

```text
QuestReadyEvent
        │
        ▼
QuestLifecycleService
        │
        └── Update status → READY
```

### Player turns in the quest

```text
QuestInteractionEvent
        │
        ▼
QuestLifecycleService
        │
        ├── Validate current status (must be READY)
        ├── Update status → COMPLETED
        └── Unlock dependent quests
```