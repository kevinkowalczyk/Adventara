# Platform execution contexts

`PlatformTaskScheduler` is the platform-independent scheduling port for global,
player, position and background work. It replaces `MainThreadExecutor` now that
background scheduling is part of the API. Its parameters use Java's `UUID`,
`Duration`, `Runnable` and integral world coordinates. Background methods return
a platform-independent `TaskHandle`; Minecraft objects and Paper scheduler
types belong to `BukkitPlatformTaskScheduler`.

| Port method                                            | Paper implementation                     | Intended state                  |
|--------------------------------------------------------|------------------------------------------|---------------------------------|
| `executeGlobal(task)`                                  | `GlobalRegionScheduler`                  | Global state and console work   |
| `executeForPlayer(playerId, task)`                     | The connected player's `EntityScheduler` | State belonging to that player  |
| `executeAt(worldId, x, z, task)`                       | `RegionScheduler`                        | State at a fixed world position |
| `executeAsync(task)`                                   | `AsyncScheduler.runNow`                  | Independent background work     |
| `scheduleAsync(delay, task)`                           | `AsyncScheduler.runDelayed`              | Delayed background work         |
| `scheduleAsyncAtFixedRate(initialDelay, period, task)` | `AsyncScheduler.runAtFixedRate`          | Repeating background work       |

The adapter always uses [Paper's Folia-compatible schedulers](https://docs.papermc.io/paper/dev/folia-support/).
Paper supplies these scheduling contexts without a server-brand switch. Global,
player and position callbacks run on Paper's normal server thread when regionized
threading is not enabled. Async callbacks remain background work on both platforms.

Player tasks follow their captured player entity across region changes. Fixed
position tasks do not follow moving entities. In the Bukkit adapter, `x` and `z`
are block coordinates and are converted to chunk coordinates by signed shifts;
this also handles negative positions correctly. Scheduling does not load a
missing world or reconnect a missing player.

The targeted methods return whether scheduling was accepted. A missing player
or world returns `false`. A player scheduler that is already retired also
returns `false`; an accepted player task is silently dropped if its entity
retires before execution. There is no global fallback for unavailable targets.
These methods do not return task completion futures. Global, player and position
callbacks must be short and must not wait for database work or another execution
context.

## Background scheduling and cancellation

Async methods use elapsed-time `Duration` values, independently of server ticks.
Delays must be non-negative; periods must be strictly positive. Durations must
fit into a signed long number of nanoseconds; larger values fail with
`ArithmeticException`. Zero-delay one-shot work uses `runNow`. Null arguments
are rejected before scheduling.

`TaskHandle.cancel()` attempts to prevent pending or future runs without
interrupting a currently running invocation. `isCancelled()` reports effective
cancellation, so cancelling a completed one-shot task does not mark it cancelled.
The adapter wraps Paper's `ScheduledTask` internally without exposing it through
the port. Fixed-rate scheduling does not provide a per-feature queue or a
serialization guarantee; callers needing ordering must coordinate it themselves.

Independent background work must not manipulate player or local world state.
Submit those operations back to `executeForPlayer` or `executeAt` instead.
Existing database executors, persistence queues and their load/save callers are
unchanged by this extension. The scheduler is available for new background jobs;
it does not replace the blocktracker's ordered persistence protocol.

## Test implementation

`TestPlatformTaskScheduler` runs global/player/position callbacks immediately,
matching the previous test adapter. Async work is queued on a virtual clock:

```java
TestPlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();
TaskHandle handle = scheduler.scheduleAsync(Duration.ofSeconds(5), task);
scheduler.advanceTimeBy(Duration.ofSeconds(5));

scheduler.executeAsync(anotherTask);
scheduler.runPendingTasks();
```

Use `runPendingTasks()` for tasks already due and `advanceTimeBy(duration)` for
elapsed time. Fixed-rate jobs run at every deadline through the requested time;
cancellation prevents future runs. Work scheduled by a callback uses that
callback's virtual execution time. The fake is single-threaded, propagates task
exceptions to the test, and creates neither worker threads nor Bukkit mocks.
It deliberately does not simulate parallel execution or real thread ownership.

## Existing callers

`PlayerDataLoader` submits quest/campaign unlock callbacks with
`executeForPlayer(playerId, ...)`. It still checks the current login generation
inside the callback, so a rejoin between scheduling and execution cannot apply
an old session's actions. A disconnected player's callback may be dropped.

`SkillCommand` captures an `Executor` with the Bukkit adapter's
`forSender(sender)` before starting database work. This convenience method stays
outside the core port because `CommandSender` is a Minecraft type. Entity
senders, including players, retain their original entity scheduler; block
command senders retain their world position; other senders use the global
scheduler. Replies therefore run in the sender's context rather than the target
player's context, and entity replies cannot move to a replacement login session.

The previous ambiguous `execute(task)` entry point was removed. New call sites
must explicitly choose the owning context. An architecture rule restricts the
scheduler and task-handle API to Java types and the platform-independent handle,
preventing Minecraft types from leaking into the API.

## Scope

This port migration does not establish full-plugin Folia compatibility. Other
adapters still use classic Bukkit scheduling or need checks for world access and
region ownership. `folia-supported` is not enabled by this change. Region tasks
also do not make operations across several independent regions transactional.
