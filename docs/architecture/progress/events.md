# Events and Lifecycle Integration

> Part of the [Quest Progress documentation](index.md).

## Event execution model

Core progress services publish through `DomainEventPublisher`; progress listeners
declare `@Subscribe` methods registered through their own lifecycle hooks.
The shared greenrobot adapters deliver synchronously on the publishing thread. The bus is a decoupling mechanism, not a thread switch.

Bukkit gameplay events enter in their owning entity or region context. `StructureDiscoveredEvent` is produced from the player movement path. A producer determines the execution context of every synchronous subscriber; publishing an event does not transfer it to a player scheduler.

## Consumed events

### Block and combat

`QuestProgressListener` consumes:

- `BlockBrokenEvent`;
- `EntityKillEvent`.

Both events carry an immutable concrete source. Block events retain tag memberships;
kill events retain the death-time position. The listener checks matching concrete
objectives once per event. There is no optional legacy classification or alias event
constructor. Incoming adapters never retain Bukkit objects in the progress domain.

Quest and achievement listeners may consume the same quest event. Skill XP is resolved independently by `GameplayProgressService` and awarded directly once per recorded action; these quest events no longer carry skill gains or trigger an XP subscriber. See [target resolution](target-resolution.md).

### Exploration

`ExplorationQuestProgressListener` consumes `StructureDiscoveredEvent` and directly
calls `QuestProgressRecorder.onStructureDiscovery` with its `StructureType`. Supported discoveries
match `StructureObjective`; no mapper to a second target enum is needed. Discovery
continues to deduplicate specific structures before publishing events.

## Published events

### `ProgressUpdatedEvent`

Published once per quest when at least one matching objective counter changes. The sidebar listener uses it to redraw the affected quest.

The event contains player and quest key rather than a copied counter map. Consumers retrieve current state through `QuestProgressQuery`, ensuring they see the completed mutation.

### `ObjectiveProgressMilestoneEvent`

Published for every newly reached milestone. It includes player, quest key, objective key, current amount, required amount, and milestone. The notification layer resolves stable keys to display names before showing a title or message.

### `QuestReadyEvent`

Published only when a quest changes from incomplete to complete during the current update. It is not emitted again for an already-complete tracker.

`QuestLifecycleEventListener` consumes the event synchronously and calls `QuestReadinessUseCase.markReady`:

```text
last objective increment
        │
        ▼
QuestReadyEvent
        │
        ▼
status ACTIVE -> READY
        │
        └─ remove cached progress; the next save deletes the persisted rows
```

The event means “all objectives are complete,” not “the quest reward has been claimed.” Completion still requires the normal quest interaction and campaign playability checks.

## Lifecycle ownership

The quest lifecycle and progress subsystem cooperate in both directions:

| Transition           | Owner                          | Progress action                    |
|----------------------|--------------------------------|------------------------------------|
| `UNLOCKED -> ACTIVE` | quest lifecycle                | `startTracking`                    |
| objective increment  | progress                       | mutate tracker and publish updates |
| `ACTIVE -> READY`    | lifecycle reacting to progress | `stopTracking`                     |
| `READY -> COMPLETED` | quest lifecycle                | no progress tracker exists         |

This boundary avoids duplicating quest-state rules in the progress service. A tracker represents runtime work for an active quest, while `QuestStatus` remains the authoritative lifecycle state.

## Adding a new progress source

A new source should:

1. publish a domain-level event containing a normalized semantic value;
2. capture immutable source values at event ingress;
3. call `QuestProgressRecorder.onBlockBreak` / the snapshot `onEntityKill` for block and enemy
   actions, or `onStructureDiscovery(player, type)` for supported structure discoveries;
4. keep Bukkit objects out of the progress service and model;
5. add listener mapping tests and an integration test using a real quest definition.

This pattern keeps source-specific filtering close to the source while reusing the same completion, dirty tracking, milestone, and lifecycle behavior.
