# Session Lifecycle, Waves, and Cleanup

> Part of the [Encounter System documentation](index.md).

## Reservation and initial start

`EncounterSessionService.start` validates the player UUID and nonblank NPC/encounter
identifiers before looking up the immutable definition. An unknown definition
returns `UNKNOWN_ENCOUNTER` without invoking the spawn adapter.

For a known definition, the service constructs a runtime session and reserves the
encounter ID with `putIfAbsent`. A competing request returns `ALREADY_RUNNING`,
including while the existing session is starting, waiting or stopping.

The successful reservation follows this order:

1. construct the first wave's sequential spawn chain;
2. attach the common `finishWave` completion handler;
3. publish a `RESERVED` lifecycle event;
4. run or schedule the wave's configured delay;
5. spawn the configured enemies after the delay gate completes.

Wiring completion before publication permits an observer to call `stop` during
reservation notification. Closing the delay gate then reaches an existing handler
and completes cleanup rather than leaving a pending start indefinitely.

Spawning is sequential within a wave: each entity must finish spawning before the
next adapter call is made. A failure prevents later entries in that chain from
spawning. The chain retains the configured enemy-group order and amount.

## Start outcomes

| Result | Meaning |
| --- | --- |
| `STARTED` | Every entity in the initial wave was spawned and the wave was marked running |
| `UNKNOWN_ENCOUNTER` | No loaded definition has the requested ID |
| `ALREADY_RUNNING` | That ID already has a reserved session |
| `FAILED` | Initial spawning failed and rollback completed |
| `ABORTED` | The start observed a stopping session and cleanup completed |

A cleanup failure completes the returned stage exceptionally. It does not return
`FAILED` while silently leaving entities behind. The reservation remains available
for a later explicit stop retry and unavailable for a new start.

`STARTED` confirms the initial wave, not eventual encounter success. A subsequent
stop or later-wave failure does not retroactively change that completed result.
A successful start and a concurrent stop can therefore legitimately overlap.

## State machine

```text
initial reservation
       │
       ▼
   STARTING ── spawning succeeds ──► RUNNING
       ▲                               │
       │                               │ cleared, another wave exists
       │                               ▼
       └──── delay elapses ──────── WAITING

STARTING / RUNNING / WAITING ── stop or failure ──► STOPPING
last RUNNING wave cleared ───────────────────────► STOPPING
STOPPING ── cleanup succeeds ──► reservation removed
```

`EncounterSessionState.canTransitionTo` defines the phase transitions. Repeating
a state is permitted, including `STOPPING` during cleanup retry. Runtime methods
add stricter operation guards: `markRunning` requires the expected current wave
in `STARTING`, and stale wave callbacks cannot change a replacement wave.

The initial configured delay remains part of `STARTING`. Later delays use
`WAITING`. There is no retained `COMPLETED`, `FAILED` or `STOPPED` state: successful
cleanup removes the session. Its final detached release snapshot is `STOPPING`.

## Defeats and wave progression

`enemyDefeated` removes the entity from the ownership index and the session's
tracked set. Unknown and duplicate deaths are ignored. It then asks the runtime
to claim the next wave if the current state is `RUNNING`, the set is empty and
another configured wave exists.

Claiming is atomic under the session monitor. It creates fresh per-wave gates,
clears the previous delay handle and moves to `WAITING`. Competing final-death
callbacks cannot claim the same next wave twice.

A death during `STARTING` does not advance the encounter before the entire spawn
chain settles. `finishWave` checks progression again after a successful spawn
completion, covering a wave whose enemies have already died by that point.

The next wave's delay starts after the previous wave is cleared. It is not measured
from encounter activation or the beginning of the previous wave. Clearing the
last wave initiates cleanup and frees the reservation when no owned entities remain.

## Common completion path

First and subsequent waves share `startWave` and `finishWave`. On success, the
service validates the expected wave, marks it running, settles the spawning gate,
completes its outcome and rechecks whether progression is already possible.

On failure or cancellation, it claims the shared stop operation **before** settling
the spawning gate. This order ensures the completion callback and a concurrent
external stop share the same cleanup attempt. Settling first could otherwise let
an immediately failed cleanup trigger an unintended second attempt.

Later-wave failure logs its spawn error and enters the same rollback path. If that
cleanup fails, it is logged and the reservation is retained. The already completed
initial start outcome remains unchanged.

## Stop and retryable cleanup

`stop` accepts a session UUID. A stale UUID cannot stop a new run using the same
encounter ID. Unknown IDs return `false` without platform calls.

For a matching run, `beginStop` atomically changes its state to `STOPPING` and
claims or reuses a cleanup future. Outside the monitor, it closes the wave's delay
gate, attempts to cancel the scheduled task and attaches cleanup to the current
wave's `spawningSettled` gate.

Cleanup waits for any in-flight spawn to report its entity UUID, including retained
partial spawns. It then attempts all tracked removals and waits for all outcomes:

- each confirmed removal clears session and reverse-index ownership;
- a failed removal remains tracked;
- only complete success removes the reservation and publishes `RELEASED`;
- failure permits a later caller to claim a new cleanup attempt for remaining entities.

Calls during an existing attempt share its completion. Cancelling a caller's
returned future does not cancel the internal spawning or cleanup workflow.
Scheduler cancellation is advisory: the closed delay gate prevents new spawning
even when task cancellation throws.

## Independence from combat attribution

The encounter advances when a tracked enemy dies, regardless of killer, damage
source or distance from the configured spawn area. The assigned player is not
checked by `enemyDefeated`. Quest kill attribution and objective-area checks apply
separately in the quest subsystem.

## Terminal outcomes and timeout

First-wave `markRunning` defines the successful-start boundary. The runtime claims
a terminal outcome together with `STOPPING` under one lock; rejected starts and
initial rollbacks produce no outcome. A session-wide timeout starts at this
boundary and is cancelled on stop. Results are applied before entity cleanup
finishes; the persistent lifecycle never treats `RELEASED` as success.

See [Outcome lifecycle](outcome-lifecycle.md) for the acknowledged result event,
player cache-generation ownership and logout/shutdown persistence barriers.
