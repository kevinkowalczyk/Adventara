# Events and Dialogue Integration

> Part of the [Encounter System documentation](index.md).

## Request versus lifecycle

The system distinguishes an explicit request from a committed reservation:

| Event | Producer | Meaning |
| --- | --- | --- |
| `EncounterStartRequestedEvent` | `DialogueConversationService` | The player selected a `START_ENCOUNTER` action |
| `EncounterSessionLifecycleEvent` with `RESERVED` | `EncounterSessionService` | This run has acquired the encounter ID |
| `EncounterFinishedEvent` | `EncounterSessionService` through `EncounterOutcomePublisher` | One terminal result for a started attempt and its originating login |
| `EncounterStatusUpdatedEvent` | `EncounterOutcomeService` | A committed change to cached player progress |
| `EncounterSessionLifecycleEvent` with `RELEASED` | `EncounterSessionService` | No owned entities remain and this run released the encounter ID |

A request does not prove that a definition exists, that the area is free or that
spawning will succeed. A reservation does not prove the first wave has spawned.
Only the service's `STARTED` result confirms initial-wave spawning.

## Dialogue reference validation

An accepted dialogue choice can reference an encounter as follows:

```yaml
id: farmer_help
start: greeting

nodes:
  greeting:
    text: "Goblins are approaching the farm. Will you help?"
    choices:
      - text: "I'll help you."
        action: START_ENCOUNTER
        encounter: farmer_rescue
      - text: "Not now."
        action: CLOSE
```

`DialogueRegistry` passes the loaded encounter IDs to `DialogueValidatorImpl` as raw strings, converted from the `EncounterId` catalogue.
`DialogueEncountersRule` requires a nonblank, known `encounter` reference for
`START_ENCOUNTER` and rejects encounter references on other actions. Existing
dialogue rules continue to enforce valid choices and mutually exclusive outcomes.

The dialogue mapper retains the reference in `DialogueChoice` and maps the action
to `DialogueAction.START_ENCOUNTER`. A quest reference is not needed.

## Confirmation flow

After validating the currently selected visible choice, `DialogueConversationService`
closes the conversation and releases its movement restriction. For a
`START_ENCOUNTER` action it then posts `EncounterStartRequestedEvent` carrying the
player UUID, originating NPC ID and configured encounter ID.

`EncounterStartListener` declares a `@Subscribe` method and calls
`EncounterStartUseCase.requestStart`. The service attaches a completion handler instead
of joining the stage. A normal result is sent through `EncounterStartFeedback`;
synchronous errors and exceptional completions are logged and reported as `FAILED`.

A `CLOSE` choice emits no encounter request and creates no attackers. Repeated
confirmations still pass through the service's exclusive reservation check.

The listener registers itself through `DomainEventSubscriptions` in `@PostConstruct`
and unregisters itself in `@PreDestroy`. Calling the service directly remains possible
for other features; those callers interpret and present its start result.

## Lifecycle publication

The service publishes `RESERVED` after installing the initial wave's completion
handler and before scheduling its delay. An observer can safely request a stop
from that callback. It publishes `RELEASED` only after all removals succeed and
conditional reservation removal succeeds.

Unknown or competing start attempts do not emit a reservation event. Failed
cleanup does not emit a release event. Natural completion, explicit stop and
successful rollback all use the same release notification; it does not contain
a gameplay success/failure reason.

Each lifecycle event carries a detached `EncounterSession` and a type. The session
UUID identifies the particular run, while the encounter ID identifies reusable
content. Reusing only the encounter ID in delayed callbacks could affect a new run
that acquired the same definition after cleanup.

## Execution and ordering

The shared greenrobot EventBus is synchronous: observers inherit the publisher's
thread. Publishing events does not schedule Minecraft work. Reentrant posts and
concurrent posting threads must not be interpreted as a globally ordered log.

Consumers should remain small, avoid blocking and revalidate session identity
inside their scheduled callbacks. The coordinator also catches runtime publication
failures and logs them so presentation failure does not strand spawning or cleanup.

The bossbar observes reservations and releases rather than dialogue requests.
Enemy counts and countdowns still come from periodic service snapshots. There are
no separate per-enemy or per-wave events. Terminal outcomes use
`EncounterFinishedEvent`; `EncounterOutcomeListener` delegates them to the lifecycle
and acknowledges processing before leave/shutdown snapshots. `RELEASED` remains
independent of that acknowledgement. See [Outcome lifecycle](outcome-lifecycle.md).

## Start feedback

`EventEncounterStartFeedback` publishes an `EncounterStartAnsweredEvent`; the notification feature's `EncounterNotificationListener` maps it to a notification, so the encounter feature does not depend on notifications:

| Result | Presentation |
| --- | --- |
| `STARTED` | Gold message that the attack has begun |
| `ALREADY_RUNNING` | Yellow message that someone is already defending the area |
| `UNKNOWN_ENCOUNTER`, `FAILED` | Red message that the attack could not start |
| `ABORTED` | Gray cancellation message |

Messages use the existing `NotificationManager`, normal priority and zero display
duration. Player-scheduler dispatch belongs to that notification subsystem.
Unexpected entity removal also reports `ABORTED` through this port after its stop
attempt settles; cleanup failures are additionally logged.

## Outcome feedback

`EncounterNotificationListener` listens to `EncounterFinishedEvent` and queues a
high-priority title through `NotificationManager`. Completed attempts show a green
success title; failed attempts show a red failure title. The existing notification
queue serializes titles and dispatches their title and sound on the player scheduler.

The listener checks the originating login generation through `PlayerLoadCoordinator`
and skips offline players and results from earlier logins. Notification delivery is
independent of the lifecycle status transition: a failed attempt still reports failure
when an earlier completion keeps the persistent status at `COMPLETED`.

Titles, subtitles and sounds are configured under `notifications.encounter-completed`
and `notifications.encounter-failed` in `messages.yml`. Both title and subtitle support
the optional `<encounter>` placeholder containing the definition ID. Bundled defaults
also apply to existing message files without these keys.
