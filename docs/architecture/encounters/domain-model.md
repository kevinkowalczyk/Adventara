# Domain Model and Service Contracts

> Part of the [Encounter System documentation](index.md).

## Shared definitions

The records in `domain.model` describe reusable content. They contain no player
state, Bukkit objects or references to active entities.

| Record | Meaning and invariants |
| --- | --- |
| `Encounter` | `EncounterId` ID (nonblank), spawn definition, nonempty ordered waves and positive timeout value |
| `EncounterSpawn` | Nonblank world name, horizontal center and positive finite radius |
| `EncounterCenter` | Finite X and Z coordinates |
| `EncounterWave` | Nonnegative delay and a nonempty ordered list of enemy groups |
| `EncounterEnemy` | Canonical `EnemyKey` target and positive amount |

```text
Encounter
  ├─ EncounterSpawn
  │    └─ EncounterCenter
  └─ List<EncounterWave>
          └─ List<EncounterEnemy>
```

Lists are copied with `List.copyOf`. A loaded definition can safely be shared
between sessions without exposing mutable SnakeYAML configuration. The world
name remains a string because it identifies server content, not a fixed enum.

Encounter identifiers use the record `EncounterId` (`encounters.domain.model`) instead of
`String`, like the quest and NPC identifiers. Definitions, statuses, sessions, events,
the reservation map and dialogue encounter conditions all use it; plain strings are
converted at the YAML mapper, database rows, Bukkit persistent data and dialogue configuration.

Enemy definitions use the shared, platform-neutral `EnemyKey`. The encounter
model has no dependency on a quest target enum or alias registry. The platform
adapter resolves the actual entity type only at its spawn boundary.

## Identity and ownership

Three IDs have different lifetimes:

- **Encounter ID:** the configured content identity (`EncounterId`) and exclusive reservation key.
- **Session UUID:** the identity of one particular run; a restart gets a new UUID.
- **Entity UUID:** the identity of one spawned enemy owned by that run.

The session also records the assigned player UUID and originating NPC ID. The NPC
ID is provenance; the service does not resolve a live NPC or read its coordinates.
The assigned player is the presentation and departure-cleanup owner. The Bukkit
layer also uses that assignment for visibility and AI target filtering. Damage
and kill attribution are not restricted to that player.

One encounter ID can have at most one reserved session. This is not an exclusive
lock on the geographical spawn area. Different encounter IDs can overlap, and one
player can own multiple different encounters.

## Detached session snapshots

`EncounterSession` in `domain.model.session` contains session/player/NPC identity,
the encounter ID, current state, a copied set of entity UUIDs and wave progress.
It is a detached observation, not an editable runtime object or persisted record.

`EncounterWaveProgress` provides:

| Field | Meaning |
| --- | --- |
| `number` | One-based current wave number |
| `count` | Total number of configured waves |
| `totalEnemies` | Configured enemy count for the current wave |
| `delaySeconds` | Configured delay before this wave |
| `secondsUntilSpawn` | Rounded-up remaining time, or zero once its delay gate settles |

The set size represents currently tracked enemies. It can grow during `STARTING`,
shrink during `RUNNING`, or shrink while `STOPPING` removes entities. The configured
total remains unchanged. A snapshot can become stale immediately after creation;
consumers must use session identity when applying delayed work.

The mutable `EncounterSessionRuntime` and per-wave `EncounterWaveRuntime` are
package-private infrastructure details. Their locks, task handles and futures do
not escape through the domain service API.

## Coordination API

`EncounterSessionService` implements four inbound ports (`EncounterStartUseCase`, `EncounterSessionControl`, `EncounterSessionQuery`, `EncounterSessionTermination`) with asynchronous mutation and detached lookup operations:

| Operation | Contract |
| --- | --- |
| `start(playerId, npcId, encounterId)` | Reserve the definition and complete after first-wave spawning or rollback |
| `stop(sessionId)` | Stop the exact run, wait for in-flight spawning and attempt all entity removals |
| `enemyDefeated(entityId)` | Consume a tracked death once; advance only after the current wave is fully cleared |
| `findSession(encounterId)` | Return the reserved run, including starting, waiting and stopping states |
| `findSessionByEntity(entityId)` | Resolve ownership while the entity remains tracked |
| `findSessionsForPlayer(playerId)` | Return immutable snapshots for all reservations assigned to a player |

The service does not require a Minecraft execution context. Its implementation
must nevertheless coordinate callbacks arriving from several schedulers; see
[concurrency](concurrency.md).

## Platform ports

`EncounterEntitySpawner.spawn` creates exactly one entity, assigns it to the
supplied session and returns its UUID after successful assignment. Each successful
UUID must be unique. `remove` must be safe to retry; a missing entity counts as
already removed. The adapter owns appropriate region/entity scheduling.

A failed spawn must leave no unreported entity. If adapter-local rollback itself
fails, `EncounterSpawnException` carries the retained entity UUID. The service
tracks it and includes it in session cleanup instead of freeing the reservation
while an attacker remains alive.

`EncounterStartFeedback` is the presentation port for start outcomes. Its Bukkit
implementation delegates delivery to the notification subsystem. The service
does not need a `Player` object to report an outcome through the request listener.

`EncounterException` and the shared `DefinitionParseException` describe configuration/startup
failures. Runtime spawn failures travel through completion stages; they are not
reinterpreted as configuration validation results.
