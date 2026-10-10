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
- lifecycle events, start feedback and the player's encounter bossbar;
- database definitions and per-player encounter outcome storage.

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
│   ├── database/       Definition and player-status persistence contracts
│   ├── service/        Outcome transition/query contracts and start result
│   ├── events/         Dialogue requests and reservation lifecycle events
│   └── exception/      Definition failures and retained partial spawns
├── application/
│   ├── port/           Definition, spawn, feedback and outcome capabilities
│   │   └── inbound/    Encounter session use-case contract
│   └── service/        Session bookkeeping, state transitions and wave workflow
├── infrastructure/
│   ├── config/         Mutable raw SnakeYAML beans
│   ├── parser/         YAML binding and structural checks
│   ├── loader/         File loading from the plugin data directory
│   ├── validator/      Semantic rules and contextual errors
│   ├── mapper/         Validated config-to-domain conversion
│   ├── registry/       Immutable startup catalogue
│   ├── database/       jOOQ definition repository and player-status DAO
│   ├── cache/          Thread-safe per-player outcome snapshots and dirty tracking
│   │   └── persistence/ Prepared loads, saves and player lifecycle integration
│   ├── lifecycle/      Explicit result actions (success and failure)
│   ├── status/service/ Cached outcome queries and conditional updates
│   └── listener/       Dialogue request-to-service bridge
└── bukkit/             Incoming listeners and progress presentation
    └── adapter/        Region/entity scheduling, spawning and start feedback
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
loads and saves player outcomes through the player-data lifecycle. Encounter
session completion and interruption update those outcomes automatically through
acknowledged result events. A session-wide timeout begins at the first successful
wave. Complete combat isolation remains outside this implementation.
These boundaries are detailed in [testing and current limitations](testing-and-limitations.md).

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

## Persistent outcomes

`EncounterDefinitionRepository` stores stable YAML keys and resolves their numeric
database IDs. Repeated upserts preserve the existing ID and player statuses.
`EncounterDao` stores one `INCOMPLETE`, `FAILED` or `COMPLETED` outcome per player
and definition. Migration `V10__encounters.sql` enforces that identity, valid status
values and cascading foreign keys.

`savePlayer` upserts only supplied, registered definitions. Omitted statuses remain
unchanged; unknown keys are ignored. Empty effective saves do not create players.
The status batch is transactional, so a failed statement rolls back all status
changes in that call. Player creation happens before the status transaction.

`readPlayerEncounters` returns every registered definition and defaults missing
player statuses to `INCOMPLETE`. It does not create players or status rows. Results
are immutable snapshots. These synchronous database operations belong on the
existing database executor when wired into player lifecycle or dialogue services;
they must not run on Folia region threads. Catalogue registration runs explicitly
after Flyway migration. Result events update cached outcomes, which can be used
by dialogue conditions without database access.

## Outcome cache

`EncounterCache` follows the `CampaignCache` API and groups outcomes by player UUID
and encounter definition key. `put` marks the existing `PlayerDataCache` dirty only
when a status changes. `putAll` merges loaded data without overwriting cached
values or creating a dirty mark; empty loads do not create a player entry.

`EncounterCacheImpl` serializes mutations per player with `ConcurrentMap.compute`
and publishes immutable inner maps. Reads and removal return detached immutable
snapshots, and `getAllCached` also freezes the outer map. Each player's snapshot is
consistent, but the combined snapshot is not globally atomic across players.
Missing data returns an empty optional or map rather than a default outcome.

Cache removal does not clear shared dirty tracking or save data. The player-data
coordinator must own save-before-unload ordering and login generation checks.
The cache performs no database or Minecraft operations; the persistence service
and player-data coordinator own lifecycle integration. Cache tests cover concurrent writes, loading
versus changes, duplicate changes and removal versus loading and snapshot reads.

## Player lifecycle persistence

`EncounterPersistenceService.prepareLoad` reads statuses on the qualified
`encounterExecutor` and returns a `PreparedPlayerDataLoad` without mutating the
cache. `PlayerDataPersistenceServiceImpl` waits for all prepared feature loads,
then publishes them through `PlayerLoadCoordinator.applyIfCurrent`. A logout or
new login invalidates the older generation. A failed read propagates instead of
creating empty data or applying partial feature loads.

Player saves run in the existing per-player queue on `playerDataExecutor`. The
encounter service persists an immutable cache snapshot alongside the other feature
services. Shared dirty versions prevent a save from marking newer changes clean.
Logout removes caches only after a successful save and an exact inactive-generation
check. The additional clean-state guard retains offline data changed during a save,
including the inactive session token needed for later autosave cleanup. Save failures
also retain dirty data for retry. A rejoin queues its load after the preceding save
and prevents the old logout from removing the new session's caches.

`PluginShutdown` invokes encounter `saveAll` through the established shutdown path.
It dispatches database work to `encounterExecutor` and waits for completion only
during shutdown. All cached players are attempted; failures are aggregated and
logged. Pending player leave saves remain tracked by the existing
`PlayerDataUnloader`. No new join/leave listeners, Bukkit dependencies or region
scheduler calls are introduced for outcome persistence.

## Outcome lifecycle services

`EncounterStatusService` supplies cached single outcomes, immutable player snapshots
and immutable filtered definition-key sets. `EncounterLifecycleService` exposes
explicit success and failure actions, checking the rules defined by `EncounterStatus`
before requesting a single conditional update through the status service. A stale
expected value returns `false` without retrying; successful changes mark the player
dirty and publish `EncounterStatusUpdatedEvent`. These result services are distinct
from the temporary session coordinator.

See [Outcome lifecycle](outcome-lifecycle.md) for the transition matrix, concurrency
contract, persistence flow and boundaries of future session/dialogue integration.
