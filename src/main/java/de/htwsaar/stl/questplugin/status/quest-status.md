# Quest Status System

## Responsibility

Manages the status of every quest for each player.

The service is responsible for loading, storing and updating quest statuses.
Every status change is persisted and published to interested listeners.

## Responsibilities

- Load player quest statuses from the database
- Cache quest statuses
- Persist status changes
- Publish status update events
- Respond to quest state requests

## Quest States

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

```text
QuestStatusService
│
├── QuestStatusDao
├── QuestStatusCache
├── QuestService
└── EventBus
```

## Events

### Receives

- `QuestRequest`

### Publishes

- `SendQuestResponse`
- `QuestStatusUpdatedEvent`

## Example

### Updating a quest status

```text
QuestLifecycleService
        │
        ▼
QuestStatusService
        │
        ├── Update cache
        ├── Persist status
        └── Publish QuestStatusUpdatedEvent
```

### Opening the quest menu

```text
QuestRequest
        │
        ▼
QuestStatusService
        │
        ├── Load quests
        ├── Read cached statuses
        └── Publish SendQuestResponse
```