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

## Events

### Receives

- `QuestInteractionEvent`
- `QuestReadyEvent`

### Publishes (indirectly)

- `QuestStatusUpdatedEvent`
- `PlayerLoadedEvent` (through `PlayerInitializer`)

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

### Design Notes
- Cache initialization and quest progression are separated.
- `PlayerInitializer` guarantees that required player data is available before gameplay starts.
- `QuestStatusInitializer` guarantees that every quest has a status entry.
- `QuestLifecycleService` is the only component allowed to perform quest state transitions.