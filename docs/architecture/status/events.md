# Status and Lifecycle Events

> Part of the [Quest Status documentation](index.md).

The `quest.domain.events.status` package contains lifecycle notifications: facts about
transitions that have happened. Core services use `DomainEventPublisher`; listeners declare
`@Subscribe` methods registered through their own lifecycle hooks. The shared greenrobot adapter dispatches synchronously on the
publishing thread.

## Player interactions are commands

Selecting a quest is not an event. Quest menus call `QuestInteractionUseCase` directly:

- `interact` (journal) activates an `UNLOCKED` quest and completes a `READY` one; every other status does nothing;
- `interactAtNpc` (NPC menu) also uses the NPC in `RequirementContext`, so a locked NPC quest is unlocked only through
  the correct character.

Because the call does not go through the bus, the events of a completion are delivered at once: the
campaign final-quest check runs before dependent quests are unlocked. Rewards are only started there; they are handed
out after the completion was [saved](../rewards/index.md#delivery). Interactions are not events, so the player
debug log does not show them; it still shows the resulting lifecycle events.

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
QuestLog (progress recording)
    ACTIVE -> READY, progress dropped
    QuestStatusUpdatedEvent(READY), then QuestReadyEvent
        │
later player interaction
        │
        ▼
    READY -> COMPLETED
        │
        ├─ QuestCompletedEvent -> rewards (handed out after a save)
        ├─ QuestCompletedEvent -> campaign final-quest check
        └─ evaluate newly unlockable quests
```

`QuestReadyEvent` is produced by progress rather than status. Status is changed by the lifecycle subscriber during the same synchronous event chain. The persisted progress rows of the ready quest are deleted by the next player save, before any tracker restarted for the same quest is written.

`QuestCompletedEvent` carries only the player and the quest key. Subscribers that need the definition, such as achievements, resolve it through `QuestCatalogQuery`. Rewards need no definition: the quest log already holds them as [claims](../rewards/index.md#reward-claims).

## Generic versus semantic events

`QuestStatusUpdatedEvent` reports every status write. Semantic events such as activated or completed are recorded by the `QuestLog` aggregate only for a valid transition, and the lifecycle publishes them in the recorded order.

Consumers that need business meaning should prefer semantic events. A generic status update can originate from `QuestStatusAdministration` and does not by itself guarantee that all lifecycle side effects ran.

## Threading rule

The event bus does not move work to the Bukkit main thread. Normal quest interactions and progress events already originate there. Login post-processing explicitly uses `PlatformTaskScheduler` before publishing unlock-related events.

Any future asynchronous producer must perform the same transfer before invoking lifecycle paths whose subscribers use Bukkit APIs.
