# Testing, Diagnostics, and Current Limitations

> Part of the [Encounter System documentation](index.md).

## Automated test boundaries

Tests follow the existing Arrange, Act and Assert conventions. They exercise raw
configuration, domain invariants and asynchronous coordination without requiring
a running Minecraft server.

| Test area                                    | Coverage                                                                                            |
|----------------------------------------------|-----------------------------------------------------------------------------------------------------|
| `EncounterParserTest`                        | Kebab-case fields, raw values, malformed shapes/scalars and duplicate keys                          |
| `EncounterLoaderTest`                        | Resource filtering, loading, empty documents, parse-error skip policy and I/O propagation           |
| `EncounterValidatorTest`                     | Required fields, duplicate IDs, spawn data, wave/enemy structure and semantic targets               |
| `EncounterMapperTest`, `EncounterDomainTest` | Typed mapping, omitted delay behavior, invariants and defensive copies                              |
| `EncounterRegistryTest`                      | Catalogue publication and validation/I/O failure handling                                           |
| `EncounterServiceTest`                       | Exclusive reservations, exact spawn calls, delays, rollback, stop races, retry and wave progression |
| `EncounterSessionRuntimeTest`                | Transition guards, stale wave identity, terminal stopping and shared cleanup ownership              |
| `EncounterServiceContextTest`                | Required dependency wiring and shared EventBus lifecycle from a direct service start                |
| `EncounterStartListenerTest`                 | Request delegation, asynchronous feedback and failure handling                                      |
| `EncounterSpawnPositionsTest`                | Horizontal sampling remains inside the configured disk                                              |

`TestPlatformTaskScheduler` advances scheduled test work without real waiting.
Pending `CompletableFuture` values model late spawns and removals. Concurrent
tests coordinate callers with latches rather than relying on sleeps.

`TestEncounterEntitySpawner` is an in-memory port implementation used in Spring
integration tests. It records UUID ownership and removes entries without creating
Bukkit entities. `TestEncounterStartFeedback` provides the corresponding feedback
boundary in the shared test configuration.

These tests do not establish live terrain suitability, other plugins' spawn-event
behavior, entity retirement behavior or actual bossbar rendering on Paper/Folia.
The Bukkit surface strategy and entity adapter require server verification for
those platform behaviors.

## Diagnostic paths

Configuration failures should first be traced through parser logs and aggregated
registry errors. A missing loaded-world name or unavailable Bukkit entity source
instead appears as a runtime spawn failure.

The adapter logs the first enemy's actual location, entity type and world difficulty.
The service logs successful initial-wave spawning with player, encounter, session
and configured spawn area. Wave-spawn, cleanup, cancellation and unexpected-removal
failures include encounter/session context where available.

The bossbar distinguishes waiting, spawning, combat and stopping. A cleanup
message is not proof that the reservation is free: only successful
cleanup removes it. Conversely, a start message confirms the first wave only;
later waves can still fail.

`findSession`, `findSessionByEntity` and `findSessionsForPlayer` expose detached
snapshots for developer diagnostics. There is currently no separate encounter
administration or retry command in this package.

## Implemented guarantees

- At most one reserved run exists per encounter definition ID.
- Every successful or reported retained partial spawn is assigned to a session.
- A wave advances only after its entire spawn chain settles and all tracked
  enemies are defeated.
- Concurrent final deaths do not schedule duplicate next waves.
- Failed cleanup retains ownership and reservation for a later stop retry.
- Delayed UI work validates session identity, and platform work uses explicit
  region/entity scheduler boundaries.

## Current limits

| Concern             | Current behavior                                                                                                                   |
|---------------------|------------------------------------------------------------------------------------------------------------------------------------|
| Timeout             | One timeout covers the attempt after the first wave successfully spawns                                                            |
| Persistence         | Session outcomes update cached player status and are persisted through PlayerData; active sessions remain memory-only              |
| Combat ownership    | Any killer or damage source can clear a tracked enemy                                                                              |
| Visibility and AI   | Hidden by default and shown to the owner; target changes filtered, but no complete combat isolation                                |
| NPC protection      | NPC identity is recorded, but NPC health, movement and survival are not encounter conditions                                       |
| Collision policy    | No encounter-specific collision or damage filter is configured                                                                     |
| Spawn containment   | Radius controls initial spawn points, not later enemy movement                                                                     |
| Terrain policies    | Only the current surface strategy is implemented                                                                                   |
| Spatial exclusivity | Different encounter IDs may overlap; reservations are keyed by ID, not region                                                      |
| Player exclusivity  | A player can own multiple different encounter IDs                                                                                  |
| Rewards and story   | Terminal outcome events exist; no encounter completion rewards or additional persistent story flags                                |
| Cleanup retry       | A later explicit `stop` retries failures; no automatic retry policy exists                                                         |
| Disable handling    | `@PreDestroy` stops all reservations and rejects new starts; removal in other Folia regions requires an available entity scheduler |
| Configuration scale | No catalogue-level cap on wave count or total configured enemies                                                                   |

Entities are marked nonpersistent, which prevents saving them as durable world
state. It does not substitute for draining active sessions during plugin disable.
On Paper, entities already owned by the disable thread are removed immediately,
and bossbars are hidden directly when that thread owns the player. On Folia,
disabling the plugin while other regions are still running can make their entity
schedulers unavailable before asynchronous cleanup finishes. Failures are logged
and reservations remain tracked; this implementation does not guarantee live
plugin unload across regions. Shutdown never bypasses region ownership or blocks
an owning thread waiting for its own scheduled tasks.

Nonpersistent entities and in-memory indexes also cannot restore a run after a
server restart. Quest cancellation is not an encounter lifecycle trigger: these
sessions start independently of quests and currently have no quest association.

Future extensions should retain the existing boundaries: lifecycle policy belongs
in the coordinator, terrain suitability in strategies, platform execution in
adapters, and presentation in player-scheduled consumers. Automatic
retry must reuse the exact-session stop/cleanup path instead of freeing a
reservation before pending spawning and entity removal have settled.

Encounter persistence tests use a controlled database worker to cover deferred cache
publication, stale logins, leave-before-load completion, rejoin during saving,
read/write failures, dirty snapshots and offline cleanup retries. SQLite integration
tests exercise the actual join/save/leave/rejoin roundtrip, clean default loading
and dirty saves. The full test suite also checks the domain/infrastructure boundary;
`EncounterDefinitionRecord` belongs to the domain model.

Outcome tests additionally exercise exactly-once terminal claims, first versus
later wave failure, timeout, deferred nested EventBus delivery, cache-generation
handover, definition registration and result persistence before shutdown entity
removal. Result application is independent of platform cleanup success.
