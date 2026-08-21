# Quest Progress System

## Responsibility

Manages the progress of all active quests and notifies the lifecycle when a quest's objectives are completed.

## Process

1. Player activates a quest.
2. `QuestLifecycleService` creates a `QuestProgressTracker`.
3. `QuestProgressService` receives progress events.
4. The corresponding tracker is updated.
5. Once all objectives are completed, a `QuestReadyEvent` is published.

## Dependencies

```text
QuestProgressService
│
├── QuestProgressDao
├── QuestService
├── QuestProgressCache
└── EventBus
```

## Events

### Receives

- `BlockBrokenEvent`
- `EntityKillEvent`

### Publishes

- `QuestReadyEvent`
- `ObjectiveProgressMilestoneReached`
- `ProgressUpdatedEvent`

## Example

### Player kills the 10th (last) Goblin

```text
HandleProgressEvent
        │
        ▼
QuestProgressService
        │
        ├── Update QuestProgressTracker
        ├── Objectives completed?
        └── Publish QuestReadyEvent
                │
                ▼
        QuestLifecycleService
                │
                └── Update quest status → READY
```