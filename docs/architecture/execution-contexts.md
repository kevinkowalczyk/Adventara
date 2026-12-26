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
The shared database worker, persistence queues and their load/save callers are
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

`PlayerPreLoginListener` blocks Paper's `AsyncPlayerPreLoginEvent` thread for up
to 10 seconds while player data loads. That thread exists for exactly this; the
client waits in the login screen meanwhile. No other code may block a platform
thread on database work.

`PlayerDataLoader` submits quest/campaign unlock callbacks with
`executeForPlayer(playerId, ...)` once the player has joined. It still checks the
current login generation inside the callback, so a rejoin between scheduling and
execution cannot apply an old session's actions. A disconnected player's callback
may be dropped. `PlayerJoinListener` kicks a player without loaded data through
`executeForPlayer` as well, because kicking inside the join event is unreliable.

`SavingRewardDeliveryDispatcher` saves the player on the database worker and then
hands out quest rewards with `executeForPlayer`. A delivery dropped by a logout is
reopened before the final save; see [reward claims](./rewards/index.md#delivery).

Admin commands under `/adventara admin` only read caches or call synchronous
use cases, so they reply directly to the sender. `/adventara admin quest` changes
the target player's quest state inside `executeForPlayer(target, ...)`, because
that state belongs to the target's context; the reply follows from there.

The previous ambiguous `execute(task)` entry point was removed. New call sites
must explicitly choose the owning context. An architecture rule restricts the
scheduler and task-handle API to Java types and the platform-independent handle,
preventing Minecraft types from leaking into the API.

## Inventory menus

Quest, skill, campaign and NPC quest controllers schedule their complete `openMenu`
operation through `executeForPlayer`. Player lookup, creating a fresh menu holder,
rendering its items and opening the inventory all happen inside that callback.
This boundary may be called from commands, inventory callbacks or asynchronous work.
The Bukkit adapter defers it to the next player tick, so opening from an inventory
click does not change the view during the original inventory transaction.

Click entry points also schedule their action and rendering in the player context.
At execution time they require the captured holder to still be the manager's current
menu for that UUID. Closing or replacing the menu before the callback runs makes the
old action harmless. Callers cancel inventory click events synchronously before
submitting work; cancellation must never be deferred.

Every opening creates a new holder. Close listeners immediately remove only the exact
holder from their event using conditional map removal. This avoids an old close event,
fired while another inventory is being opened, removing the newly registered menu.
The close cleanup only touches the concurrent registry and needs no further scheduling.

Direct menu/rendering methods remain internal to the player-context flow; the concurrent
registry does not make the inventories themselves thread-safe. As with other UUID-based
player submissions, work binds to the connected player when submitted and may be dropped
on disconnect. Async callers whose results belong to an older login must still use the
existing session-generation checks before submitting work.

The Achievement GUI follows this same holder lifecycle and player scheduling contract.
Paging, filters and coalesced refreshes use in-memory snapshots; source queries and
rendering never unlock achievements. See [Achievements](./achievements.md).

## Scope

This port migration does not establish full-plugin Folia compatibility. Other
adapters still use classic Bukkit scheduling or need checks for world access and
region ownership. `folia-supported` is not enabled by this change. Region tasks
also do not make operations across several independent regions transactional.
