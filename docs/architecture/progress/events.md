# Events and Lifecycle Integration

> Part of the [Quest Progress documentation](README.md).

## Event execution model

The project uses Guava `EventBus`. Calls to `post` are synchronous: subscribers run on the thread that posts the event. The bus is a decoupling mechanism, not a thread switch.

Most Bukkit gameplay events enter on the main thread. `StructureDiscoveredEvent` is also currently produced from the player movement path. If a future producer posts from another thread, its progress listener will run there unless the producer explicitly transfers execution to the main thread.

## Consumed events

### Block and combat

`QuestProgressListener` consumes:

- `BlockBrokenEvent`;
- `EntityKillEvent`.

Both events carry an optional normalized quest target. Empty targets are ignored. This keeps material/entity mapping in the Minecraft integration layer and prevents the progress domain from depending on Bukkit types.

One event can be consumed by several independent features. For example, a block event may update both skill experience and quest progress without either subsystem calling the other.

### Exploration

`ExplorationQuestProgressListener` consumes `StructureDiscoveredEvent`. `ExplorationMapper` translates supported structures as follows:

| Structure type | Quest target   |
|----------------|----------------|
| `ANCIENT_CITY` | `ANCIENT_CITY` |
| `VILLAGE`      | `VILLAGE`      |

Unknown mappings produce `Optional.empty()` and no progress update. This explicit adapter lets exploration evolve its own structure model without leaking it into the generic progress service.

## Published events

### `ProgressUpdatedEvent`

Published once per quest when at least one matching objective counter changes. The sidebar listener uses it to redraw the affected quest.

The event contains player and quest key rather than a copied counter map. Consumers retrieve current state through the service, ensuring they see the completed mutation.

### `ObjectiveProgressMilestoneEvent`

Published for every newly reached milestone. It includes player, quest key, objective key, current amount, required amount, and milestone. The notification layer resolves stable keys to display names before showing a title or message.

### `QuestReadyEvent`

Published only when a quest changes from incomplete to complete during the current update. It is not emitted again for an already-complete tracker.

`QuestLifecycleServiceImpl` consumes the event synchronously:

```text
last objective increment
        │
        ▼
QuestReadyEvent
        │
        ▼
status ACTIVE -> READY
        │
        └─ remove cached and persisted progress
```

The event means “all objectives are complete,” not “the quest reward has been claimed.” Completion still requires the normal quest interaction and campaign playability checks.

## Lifecycle ownership

The quest lifecycle and progress subsystem cooperate in both directions:

| Transition           | Owner                          | Progress action                    |
|----------------------|--------------------------------|------------------------------------|
| `UNLOCKED -> ACTIVE` | quest lifecycle                | `createProgress`                   |
| objective increment  | progress                       | mutate tracker and publish updates |
| `ACTIVE -> READY`    | lifecycle reacting to progress | `deleteProgress`                   |
| `READY -> COMPLETED` | quest lifecycle                | no progress tracker exists         |

This boundary avoids duplicating quest-state rules in the progress service. A tracker represents runtime work for an active quest, while `QuestStatus` remains the authoritative lifecycle state.

## Adding a new progress source

A new source should:

1. publish a domain-level event containing a normalized semantic value;
2. add a small listener or mapper when its source type differs from `QuestTargetType`;
3. call `handleProgress(player, target)`;
4. keep Bukkit objects out of the progress service and model;
5. add listener mapping tests and an integration test using a real quest definition.

This pattern keeps source-specific filtering close to the source while reusing the same completion, dirty tracking, milestone, and lifecycle behavior.
