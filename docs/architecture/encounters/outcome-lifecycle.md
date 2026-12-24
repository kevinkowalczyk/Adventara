# Encounter Outcome Lifecycle

Persistent results and temporary sessions represent different concerns. A session
can be waiting, spawning, running or stopping; the player's stored result remains
`INCOMPLETE`, `FAILED` or `COMPLETED`. Starting another attempt does not erase a
previous failure, and a later failure does not erase an earlier completion.

## Transition rules

`EncounterOutcomeService` checks the domain rules defined by
`EncounterStatus.canTransitionTo` before requesting a status update:

| Current outcome | INCOMPLETE | FAILED | COMPLETED |
|-----------------|------------|--------|-----------|
| INCOMPLETE      | No change  | Allowed | Allowed |
| FAILED          | Rejected   | No change | Allowed |
| COMPLETED       | Rejected   | Rejected | No change |

`COMPLETED` is terminal. Repeating an action does not publish another update or
increment the shared dirty version. Missing cache data does not represent an
incomplete attempt: it can indicate an unloaded player or an unknown definition.
The services never create outcomes for such entries.

## Service responsibilities

`EncounterStatusStore` (application port, implemented by `EncounterCache`) provides:

- `get(player, encounterId)`: an optional cached result;
- `getAll(player)`: an immutable `PlayerEncounterStatuses` snapshot of cached outcomes, empty when not loaded;
- `compareAndSet(player, encounterId, expected, status)`: one atomic update matching
  the expected cached outcome, without checking lifecycle rules and without events.

The store does no database or Minecraft work. `EncounterOutcomeService` handles explicit
success through `completeEncounter` and failure through `failEncounter`. It reads the
current outcome, checks the transition rules, makes one conditional update on the store
and publishes `EncounterStatusUpdatedEvent` only when the store accepted it.
Both actions report whether a change actually occurred. Interfaces describe inputs
and return values with Javadoc.

## Concurrent updates and events

`EncounterCache.compareAndSet` checks the expected result and replaces it inside
one per-player `computeIfPresent` operation. It cannot recreate an unloaded player,
and a successful change follows the cache's existing dirty-tracking path.
Each lifecycle action reads once and attempts at most one update. A competing
change causes the action to return `false`; there is no retry loop. In that case,
no update event is published for the rejected action. A racing completion may
therefore return `false` if another action commits failure first. Completion can
still be requested explicitly afterwards. Cache-only processing does not require
an entity scheduler. Minecraft side effects must be dispatched to their owning
player, entity or region scheduler by their consumers.

A successful transition publishes `EncounterStatusUpdatedEvent`, containing the
player UUID, definition key, previous outcome and new outcome. Publication happens
after commit. Concurrent delivery can differ from commit order; consumers needing
the current state should query the status service rather than treat event arrival
order as authoritative. Event handlers must observe the existing platform-thread
rules for any Minecraft side effects.

Changed outcomes are saved through the existing PlayerData dirty-save and leave
paths. A SQLite integration test verifies failure, later completion, persistence,
logout and reload without changing a completed outcome.

## Session results and start boundary

A successfully started attempt begins when the entire first wave has spawned and
`EncounterSessionRuntime.markRunning` commits `RUNNING`. Reserving an encounter,
waiting for its first delay or spawning only part of the first wave does not count
as a started attempt. Rejected requests and rolled-back initial waves publish no
result and leave persistent status unchanged.

`EncounterOutcome` has only `FAILED` and `COMPLETED`. `EncounterFinishedEvent`
contains the session UUID, player UUID, encounter ID, originating login generation
and terminal outcome. The session runtime claims the outcome and `STOPPING` under
one lock. Concurrent final enemy death and abort therefore select exactly one
result. Cleanup retries cannot claim another result.

All waves defeated produces `COMPLETED`. Explicit stop, timeout, player death,
player departure, unexpected attacker removal and shutdown produce `FAILED` for
started attempts. Later-wave spawning failure also fails the already started
attempt. The timeout is one async task for the whole attempt, beginning at first
wave commit; stop cancels it separately from any wave-delay task. Failure to
schedule this timeout fails the committed attempt and rolls back its entities.

The coordinator publishes the result before initiating entity cleanup. Cleanup
may fail or wait for platform schedulers while the outcome has already been
recorded. `EncounterSessionLifecycleEvent.Type.RELEASED` remains a resource signal,
not a result: rollback and aborted attempts also release resources.

## Acknowledged result processing

`EncounterOutcomeListener` implements the `EncounterOutcomePublisher` port and
subscribes to `EncounterFinishedEvent`. It delegates to the existing lifecycle
service under the originating cache-generation guard. The publisher returns a
completion stage acknowledging application or rejection; processing failures
complete it exceptionally. The immutable event itself carries no callbacks or
mutable futures.

This acknowledgement is necessary because greenrobot defers a reentrant event until
the current event's subscribers return. For example, stopping an encounter inside
`PlayerLeftEvent` posts its result, but a fast database worker could otherwise
save and remove player data before the result listener runs.

Each reservation has an `outcomeApplied` future from creation. The coordinator
retains it in a pending-result index even if entity cleanup has already removed
the active reservation. `stopForPlayer(player, generation)` includes both active
reservations and pending results for that login. It waits for result application,
never entity removal. A cancelled initial attempt acknowledges immediately even
if spawning is still in flight and rollback continues asynchronously.

## Logout, rejoin and cache ownership

`PlayerDataPersistenceService.saveAndRemove` installs a result barrier in the
per-player persistence queue as it marks the login inactive. It then stops that
login's encounters outside coordinator locks. Only after the result barrier
completes does it save a dirty snapshot and conditionally unload clean data.
`PlayerDataUnloader` remains the single domain `PlayerLeftEvent` subscriber
responsible for this coordinated save; a separate encounter-left listener is no
longer needed. A stale leave generation cannot stop attempts of a newer login.

`PlayerLoadCoordinator` distinguishes the current login generation from the
cached-data generation. Starting a new login invalidates old loads immediately,
but its queued load waits for the preceding leave save. Until that queued load
publishes or adopts data, the cache still belongs to the previous login and its
already determined result may be applied before saving. `applyLoadedData` changes
cache ownership atomically only after successful publication; afterwards old
result events cannot modify the new cache. The dirty-retained reconnect path also
adopts ownership through this method. `currentSession` exposes only a loaded
active login, so encounters cannot start while it is still loading.

The queue installs operations under its monitor and releases their submission
gate afterwards. It never invokes potentially blocking work under that monitor;
a rejoin can still create its generation while another thread prepares post-load
data. No database work runs under the cache-generation guard.

## Shutdown and definition registration

`PluginShutdown` reaches `EncounterSessionTermination.shutdownSessions` through the encounter
`PlayerSessionEndParticipant` and waits
for result application before persistence snapshots. It does not wait for entity
removal. The session coordinator depends on the result listener, which therefore
remains registered while results are emitted. The coordinator's own `@PreDestroy`
is an idempotent, nonblocking cleanup fallback. Live plugin unload across Folia
regions still has the platform limitations described in the
[testing guide](testing-and-limitations.md).

`Adventara.onEnable` invokes `EncounterDefinitionRegistrar.registerDefinitions`
after Flyway migration and before plugin/listener initialization. Registration
upserts validated YAML IDs in sorted order, retaining definitions and player
history absent from the current catalogue. It must not run in `@PostConstruct`:
production migrates the database after Spring refresh. Database failures abort
startup. The existing DAO then supplies `INCOMPLETE` for registered definitions
without a player result; dialogue evaluation itself creates no defaults.

## Tests and remaining boundaries

Tests cover wave completion, explicit abort, first/later wave failures, timeout,
timeout scheduler failure, once-only results under concurrent completion/abort,
removal failure/retry and pending initial-spawn cancellation. Listener tests cover
nested dispatch, cache handover, stale/absent generations and processing failure.
SQLite integration tests cover fresh YAML registration, default loading,
completion roundtrip, domain player departure, rejoin during deferred result
delivery, stale old events and shutdown before pending entity removal. No Bukkit
mocks or server tests are required for these lifecycle paths.

Persistent results now drive dialogue encounter conditions. Active encounter
sessions themselves remain memory-only. Rewards, extra story flags, party
encounters and complete combat isolation are separate features.
