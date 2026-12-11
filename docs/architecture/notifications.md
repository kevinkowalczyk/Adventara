# Notification delivery

Notifications translate quest, campaign, achievement, encounter, skill and exploration events into player feedback. They do
not change domain state. The application owns immutable message data, queue policy and delivery
outcomes; Bukkit owns scheduling, configuration-based rendering and output.

## Boundaries

```text
notification/application/model/    Notification records, priorities, results and session tokens
notification/application/port/outbound/  NotificationSender
notification/application/service/  Factory, queue and NotificationCoordinatorService
notification/bukkit/adapter/       Scheduler driver, sender and presentation helpers
notification/bukkit/listener/      Domain-event translation and registration
notification/bukkit/messages/      Existing message configuration helper
```

`Notification` is a sealed family of immutable records describing configured titles,
achievement unlocks, level changes, ability changes, objective milestones and encounter
start feedback. They contain plain values and existing domain enums. Neither Bukkit types,
Adventure components nor executable render callbacks cross the boundary. The application
factory creates these records; `NotificationPresenter` resolves templates, formatted names,
colors, sounds and title components only inside the output adapter.

The existing `NotificationSender` is the only output port. Its synchronous `send` method
accepts a player UUID and message data. The caller must already be in the recipient's
execution context; the Bukkit driver establishes that context. The result describes the
actual output attempt, rather than merely scheduler acceptance. No redundant scheduler hop
or `CompletionStage` is required for this synchronous handoff.

`NotificationCoordinator` owns queue admission, selection, sequence validity and outcome
policy. `NotificationManager` is the Bukkit scheduler driver: it asks the coordinator for
work in the player callback, schedules the returned delay, and attaches the cancellable
timer to the captured session. It depends on the coordinator interface, not its implementation.
The application never dispatches platform work through `PlatformTaskScheduler`.

## Ordering and overload

Each player has one delivery sequence. The first display is submitted through
`PlatformTaskScheduler.executeForPlayer`, which the Paper adapter executes on the
next entity tick. Notifications arriving before that callback form a small burst.
This lets a completion overtake a pending unlock even when the unlock was enqueued first.

The next message is selected by priority:

1. `HIGH`: quest ready/completed, campaign completed, achievement unlocked, encounter outcome, skill level up.
2. `NORMAL`: quest/campaign unlocked or started, ability upgrades, newly discovered structures.
3. `LOW`: objective progress milestones.

A sequence number preserves admission order within a priority. A running notification
is never interrupted. Priority applies only to pending entries; continuous high-priority
traffic can delay lower priorities. Independent publishers have no global chronological
ordering: FIFO refers to the order in which a player's queue accepts their submissions.

At most twelve notifications may wait, in addition to the active notification. A more
important new notification replaces the newest entry of the lowest pending priority.
Equal or less important new messages are rejected when full, preserving earlier messages.
The queue does not merge progress events or erase domain history; it only selects feedback.

Example: an unlock, a quest completion and a milestone enter before delivery starts.
The sequence shows completion, unlock, milestone. Two completions retain their relative
arrival order. If a title has already started, even a new completion waits for it to finish.

## Timing and appearance

`Notification.displayDuration()` returns a Java `Duration`, rather than an ambiguous
tick count. A title has 200 ms fade-in, 1,800 ms stay and 400 ms fade-out. Its reserved
queue time is exactly the sum of those phases. Each notification is followed by a
200 ms gap. Chat messages reserve 350 ms, so consecutive chat messages are 550 ms apart.
Encounter-start chat feedback reserves no additional display time and is followed by only
the 200 ms gap. The next player callback may add an entity tick of scheduling latency.

Titles use short state labels, a consistent color scheme and a white subject subtitle.
Skill labels use readable names instead of raw enum constants. Chat notifications use
compact layouts without empty lines. Progress bars have ten segments and clamp to
0–100%; invalid targets render zero progress rather than failing or allocating huge bars.

Default quest, campaign and discovery texts remain in `messages.yml`.
`notifications.structure-discovered` configures the discovery title, the `<structure>`
subtitle placeholder and a quiet chime. Structure names are formatted from `StructureType`
(e.g. `ANCIENT_CITY` becomes `Ancient City`). The discovery service emits the event only
for the first discovery of that structure per player and world, so re-entry does not
produce another notification. The bundled resource has
updated styling. Existing server-side `messages.yml` values override bundled defaults
and are intentionally preserved; operators can copy the new templates selectively.

## Threading and lifecycle

`NotificationCoordinator` accepts submissions from any thread through the scheduler driver. A short lifecycle lock
coordinates queue creation and shutdown; each player's state has its own monitor.
No player delivery runs while holding the shared lifecycle lock. Queues from different
regions can therefore deliver independently.

`PlatformTaskScheduler.scheduleAsync` only measures elapsed time. Its callback submits
the actual delivery through `executeForPlayer`. `BukkitNotificationSender` resolves and
uses the player exclusively inside that context. Global scheduling is not used.

Every callback captures an immutable `NotificationSession` token for the exact queue sequence. Both the async continuation and the
player callback verify that the token still identifies the map's current sequence. `PlayerLeftEvent`
removes the queue and cancels its timer. A callback already submitted to Paper cannot
be canceled through the current port, but becomes harmless after queue removal.
A rejoin gets a new state, which stale callbacks cannot consume or delete.
`@PreDestroy` prevents new admissions, clears all queues and cancels their timers;
each notification listener unregisters its native event subscription through the
registration port during its own `@PreDestroy`, while queue cleanup remains in the
notification service.

The output port distinguishes three outcomes:

| Result | Queue response |
| --- | --- |
| `DELIVERED` | Consume the message and wait its display duration plus the gap. This confirms handoff, not that the client displayed it. |
| `UNAVAILABLE` | Discard all pending messages for that sequence. A later admission gets a fresh token. |
| `FAILED` | Consume the attempted message, log the failure and continue after its reserved duration plus the gap. |

A title may already have appeared before its sound fails, so failed messages are never
retried automatically. Unexpected sender exceptions receive the same failure handling.
Scheduler rejection discards only the captured sequence so later submissions can start
another one. A late cancellation or failed callback cannot remove a newer session.
A timer attached after logout is immediately cancelled. The coordinator rechecks session
validity after the sender returns, covering reentrant cleanup during an output attempt.

## Verification

`NotificationQueueTest` checks priority, FIFO and bounded replacement.
`NotificationCoordinatorTest` checks outcome policies and session identity directly.
`NotificationManagerTest` uses virtual time, queued player callbacks and a sender boundary
without Bukkit server mocks. It checks burst selection, full title duration, disconnect
and rejoin races, shutdown, offline recipients, failure recovery, overflow and concurrent
admissions. Architecture tests prohibit platform or Adventure dependencies and functional
render callbacks in application message data. `NotificationPresentationTest` checks safe progress bars and readable text.
An existing listener test additionally checks quest ID-to-display-name resolution.
The shared Spring test configuration supplies a plain successful `NotificationSender`
test implementation, allowing application beans to load without Bukkit output adapters.

An in-game visual check has not been performed in this workspace. For server acceptance,
complete a quest that unlocks another quest and a campaign, trigger a level-up with ability
upgrades, leave during a title and rejoin, and repeat with two players in separate Folia
regions. Check title transitions, ordering, sound volume and the absence of stale messages.
