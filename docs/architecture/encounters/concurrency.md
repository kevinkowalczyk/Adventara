# Concurrency and Asynchronous Coordination

> Part of the [Encounter System documentation](index.md).

## Execution model

The coordinator can receive dialogue requests, async delay callbacks, region-owned
spawn completions, entity deaths and entity-removal completions on different
threads. greenrobot EventBus does not transfer those calls to a global Minecraft thread.

The implementation separates Java bookkeeping from platform operations:

| Responsibility | Coordination mechanism |
| --- | --- |
| Reserve an encounter ID | `ConcurrentMap.putIfAbsent` |
| Find an entity's owner | Concurrent reverse index keyed by entity UUID |
| Update one session's state, wave and owned set | Synchronized `EncounterSessionRuntime` methods |
| Expose progress to readers | Detached immutable snapshots |
| Wait for delays, spawns and cleanup | Completion-stage chains and per-wave gates |
| Access terrain or modify entities | Adapter-owned region/entity schedulers |

The maps protect their structure. They do not replace the session monitor, which
protects related mutable fields as one bookkeeping unit.

## Reservation and entity indexes

`EncounterSessionService` holds two indexes:

```text
encounter ID → EncounterSessionRuntime
entity UUID  → EncounterSessionRuntime
```

The reservation remains present in every session state, including failed cleanup.
Conditional removal uses both encounter ID and runtime identity, protecting a
replacement reservation from an older completion callback.

The reverse index makes death and removal handling independent of scanning every
active encounter. Successfully spawned and retained partial-spawn entities are
registered there. Confirmed removal or death clears their ownership.

These indexes and a session snapshot are not a single cross-map transaction.
Callers should use the dedicated lookup operations rather than infer consistency
by independently combining observations across maps.

## Session monitor boundary

The session monitor covers wave selection, state transitions, entity-set mutation,
delay-handle ownership, cleanup-attempt ownership and snapshot creation. It allows
the final two concurrent deaths to race without creating two next waves.

No scheduler call, adapter call, EventBus publication or future completion occurs
while holding that monitor. Completion-stage callbacks may execute immediately;
completing a future under the lock could otherwise reenter the service or invoke
platform operations inside a bookkeeping critical section.

`beginStop` returns a `StopOperation` containing the captured wave, delay handle,
cleanup future and whether this caller owns starting cleanup. The service performs
external effects after leaving the monitor. A failed attempt resets ownership only
if it still matches the recorded cleanup future.

## Independent wave gates

Each `EncounterWaveRuntime` has two futures:

- `delayElapsed`: allows the sequential spawn chain to begin, or fails it on stop
  or scheduler failure;
- `spawningSettled`: confirms that the whole chain has finished reporting entities,
  whether spawning succeeded, failed or was cancelled.

```text
delay gate → spawn A → spawn B → ... → finishWave
                                         │
                                         ▼
                                spawning-settled gate
                                         │
stop request ────────────────────────────► cleanup → release or retry
```

Every wave gets fresh gates. Cleanup captures the current wave rather than using
the first wave's already completed future. It therefore waits for a late enemy
from an in-flight later-wave spawn before attempting removal.

Expected-wave identity is checked separately from the phase transition table.
A callback from an earlier wave cannot set the current one running or restart its
spawning. `STOPPING` cannot transition back into a playable phase.

## Delay cancellation and timing

Positive delays use `PlatformTaskScheduler.scheduleAsync(Duration, Runnable)`.
Zero delays execute directly. The Runnable only changes Java bookkeeping and
settles the delay gate; terrain access remains the adapter's responsibility.

A stop completes the delay gate exceptionally even if no scheduler handle has
been stored yet. If scheduling subsequently returns a handle for a stopped or
superseded wave, the service cancels it. Throwing cancellation is logged without
reopening the gate or preventing cleanup.

Countdown snapshots use a deadline based on `System.nanoTime`, with positive
remaining durations rounded up to whole seconds. The deadline is created with the
wave runtime. This is an approximate presentation timer, not a separate authority
for starting the wave. The scheduled callback and gate determine actual execution.
Once the delay gate settles, the displayed remaining time is zero.

## Future and observer contracts

Public mutation results use minimal completion stages. A caller can observe or
cancel its own converted future without cancelling the internal session workflow.
Callers should attach callbacks instead of blocking a region or entity thread.

Lifecycle observers receive snapshots after committed reservation/release changes.
They execute on the publisher's thread and must dispatch platform work explicitly.
Concurrent publishers and queued player callbacks have no global delivery order;
the bossbar compares the session UUID with the current reservation before showing it.

See [Minecraft integration](minecraft-integration.md) for the adapter's execution
contexts and the special handling of retired entity callbacks.
