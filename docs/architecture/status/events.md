# Status and Lifecycle Events

> Part of the [Quest Status documentation](index.md).

The `quest.domain.events.status` package contains both input events and lifecycle
notifications. Core services use `DomainEventPublisher`; listeners declare
`@Subscribe` methods registered through their own lifecycle hooks. The shared greenrobot adapter dispatches synchronously on the
publishing thread.

## Interaction events

### `QuestInteractionEvent`

Represents a player selecting a quest, normally from a menu. The quest lifecycle interprets the current status:

- `UNLOCKED` activates the quest;
- `READY` completes it;
- every other status does nothing.

### `NpcInteractionEvent`

Carries player, quest key, and NPC ID. The lifecycle uses the NPC in `RequirementContext`, allowing a locked NPC quest to be unlocked only through the correct character. An already-unlocked quest is activated, and a ready quest is completed.

## Lifecycle events

| Event                     | Meaning                                    | Principal consumers               |
|---------------------------|--------------------------------------------|-----------------------------------|
| `QuestUnlockedEvent`      | requirements changed a quest to `UNLOCKED` | notifications                     |
| `QuestActivatedEvent`     | player accepted the quest                  | notifications                     |
| `QuestReadyEvent`         | progress completed every objective         | lifecycle, sidebar, notifications |
| `QuestCompletedEvent`     | ready quest was turned in                  | campaigns, rewards, notifications |
| `QuestStatusUpdatedEvent` | status cache received a new value          | generic observers/debugging       |

Most lifecycle events implement `DebuggableEvent`, allowing correlation-aware logging without teaching the status service about the debug presentation.

## Completion chain

```text
final objective increment
        │
        ▼
QuestReadyEvent
        │
        ▼
QuestLifecycleEventListener -> QuestReadinessUseCase
    ACTIVE -> READY
    removes progress
        │
later player interaction
        │
        ▼
    READY -> COMPLETED
        │
        ├─ QuestCompletedEvent -> rewards
        ├─ QuestCompletedEvent -> campaign final-quest check
        └─ evaluate newly unlockable quests
```

`QuestReadyEvent` is produced by progress rather than status. Status is changed by the lifecycle subscriber during the same synchronous event chain. The persisted progress rows of the ready quest are deleted by the next player save, before any tracker restarted for the same quest is written.

`QuestCompletedEvent` carries only the player and the quest key. Subscribers that need the definition, such as rewards and achievements, resolve it through `QuestCatalogQuery`.

## Generic versus semantic events

`QuestStatusUpdatedEvent` reports every status write. Semantic events such as activated or completed are recorded by the `QuestLog` aggregate only for a valid transition, and the lifecycle publishes them in the recorded order.

Consumers that need business meaning should prefer semantic events. A generic status update can originate from `QuestStatusAdministration` and does not by itself guarantee that all lifecycle side effects ran.

## Threading rule

The event bus does not move work to the Bukkit main thread. Normal quest interaction and progress events already originate there. Login post-processing explicitly uses `PlatformTaskScheduler` before publishing unlock-related events.

Any future asynchronous producer must perform the same transfer before invoking lifecycle paths whose subscribers use Bukkit APIs.
