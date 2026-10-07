# Encounter System

The encounter system runs configured sequences of enemies for one assigned player.
An NPC dialogue can request an encounter without activating a quest. Definitions
are shared immutable content; active sessions, spawned entities and wave progress
are temporary runtime state.

## Responsibilities

The encounters package owns:

- parsing, validating and mapping encounter YAML files;
- the startup catalogue indexed by encounter ID;
- exclusive reservations, session identity and wave progression;
- delayed spawning, entity ownership and retryable cleanup;
- the Bukkit spawn adapter and surface-position strategy;
- lifecycle events, start feedback and the player's encounter bossbar.

The dialogue package owns NPC conversation choices and explicit consent. The quest
package supplies the shared semantic enemy target vocabulary, but encounter
activation does not change quest status or require an active quest. Ordinary quest
kill progress remains a separate subsystem.

## Package map

```text
encounters/
├── domain/
│   ├── model/          Immutable definitions, spawn area and enemy groups
│   │   └── session/    Detached session snapshots, states and wave progress
│   ├── service/        Coordination, spawn and feedback contracts
│   ├── events/         Dialogue requests and reservation lifecycle events
│   └── exception/      Definition failures and retained partial spawns
├── infrastructure/
│   ├── config/         Mutable raw SnakeYAML beans
│   ├── parser/         YAML binding and structural checks
│   ├── loader/         File loading from the plugin data directory
│   ├── validator/      Semantic rules and contextual errors
│   ├── mapper/         Validated config-to-domain conversion
│   ├── registry/       Immutable startup catalogue
│   ├── service/        Session bookkeeping, state transitions and wave workflow
│   └── listener/       Dialogue request-to-service bridge
└── bukkit/             Region/entity scheduling, spawning, listeners and presentation
```

## Main flow

```text
encounters/*.yml
       │
       ▼
raw beans → validation → domain definitions → EncounterRegistry
                                                    │
NPC choice: START_ENCOUNTER                          │
       │                                            │
       ▼                                            ▼
EncounterStartRequestedEvent → listener → EncounterService.start
                                                    │
                           reserve → delay → spawn first wave
                                                    │
                                     tracked enemy deaths
                                                    │
                      next wave + delay, or final cleanup and release
```

The same service can be called directly by another feature. Presentation observes
actual reservations and releases, so it does not depend on the dialogue trigger.

## Design boundaries

`EncounterServiceImpl` coordinates Java futures, UUIDs and domain records. It does
not access Minecraft worlds, locations or entities. The `EncounterEntitySpawner`
port owns platform scheduling and entity operations. Terrain suitability is a
separate `EncounterSpawnLocationStrategy`, currently implemented for surface mobs.

An explicit state machine defines legal phase transitions. Session guards also
check the expected wave and current enemy count. First and later waves share the
same completion and rollback workflow. Lifecycle observers receive immutable
snapshots and must schedule their own platform work.

The Bukkit adapter hides enemies by default and shows them to the assigned player;
a target listener restricts AI target changes to that player. The implementation
still has no persisted progress, automatic timeout or complete combat isolation.
These boundaries
are detailed in [testing and current limitations](testing-and-limitations.md).

## Documentation map

- [Definitions, parsing and validation](definitions.md)
- [Domain model and service contracts](domain-model.md)
- [Session lifecycle, waves and cleanup](lifecycle.md)
- [Concurrency and asynchronous coordination](concurrency.md)
- [Events and dialogue integration](events.md)
- [Minecraft spawning and presentation](minecraft-integration.md)
- [Testing, diagnostics and current limitations](testing-and-limitations.md)

Related guides describe [NPC dialogues](../dialogue/index.md),
[platform execution contexts](../execution-contexts.md) and
[notification delivery](../notifications.md).
