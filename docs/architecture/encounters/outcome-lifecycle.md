# Encounter Outcome Lifecycle

Persistent results and temporary sessions represent different concerns. A session
can be waiting, spawning, running or stopping; the player's stored result remains
`INCOMPLETE`, `FAILED` or `COMPLETED`. Starting another attempt does not erase a
previous failure, and a later failure does not erase an earlier completion.

## Transition rules

`EncounterLifecycleServiceImpl` checks the domain rules defined by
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

`EncounterStatusService` lives in the domain service package. It provides:

- `getEncounterStatus(player, encounterId)`: an optional cached result;
- `getAllFor(player)`: an immutable snapshot of cached outcomes;
- `getEncountersWithStatus(player, status)`: immutable matching definition keys;
- `compareAndSetStatus(player, encounterId, expected, status)`: one atomic update
  matching the expected cached outcome, without checking lifecycle rules.

`EncounterStatusServiceImpl` reads the existing cache and does no database or
Minecraft work. `EncounterLifecycleServiceImpl` handles explicit success through
`completeEncounter` and failure through `failEncounter`. It reads the current
outcome, checks the transition rules and requests a conditional update from the
status service.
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
still be requested explicitly afterwards. Callers should normally serialize
actions through the player scheduler; atomic updates protect against stale writes
from other execution contexts.

A successful transition publishes `EncounterStatusUpdatedEvent`, containing the
player UUID, definition key, previous outcome and new outcome. Publication happens
after commit. Concurrent delivery can differ from commit order; consumers needing
the current state should query the status service rather than treat event arrival
order as authoritative. Event handlers must observe the existing platform-thread
rules for any Minecraft side effects.

Changed outcomes are saved through the existing PlayerData dirty-save and leave
paths. A SQLite integration test verifies failure, later completion, persistence,
logout and reload without changing a completed outcome.

## Integration boundaries

These services provide explicit actions for future session-result handlers and
status-dependent dialogue conditions. They do not automatically interpret
`EncounterSessionLifecycleEvent.Type.RELEASED`: that event confirms entity cleanup
and reservation release, including after failed starts and explicit aborts.
Automatic outcome handling needs a distinct success/failure signal and coordination
with player unloading and login generations. That integration remains separate,
as do YAML-to-database definition registration, rewards and dialogue validation.

Tests cover the complete transition matrix, invalid inputs, missing player data,
immutable reads, idempotency, competing updates, removal between read and commit,
and the database roundtrip. Concurrent tests use `ConcurrentTestActions` without
Bukkit mocks.
