# Domain event transport

Feature services publish domain events through application-owned interfaces. The current
transport is greenrobot EventBus for plain Java. Listeners use its native `@Subscribe`
annotation directly; there is no custom handler annotation, runtime subscriber generation
or reflection-based dispatch layer maintained by Adventara.

## Contracts and implementations

| Type                                                               | Responsibility                             |
|--------------------------------------------------------------------|--------------------------------------------|
| `shared.domain.DomainEvent`                                        | Neutral marker for published domain events |
| `shared.application.port.outbound.DomainEventPublisher`                     | Publish an event without knowing the bus   |
| `shared.application.port.outbound.DomainEventSubscriptions`                 | Register a native annotated listener       |
| `shared.infrastructure.adapter.GreenrobotDomainEventPublisher`     | Delegate publication to greenrobot         |
| `shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions` | Own native registration and unregistration |

Both adapters share one bootstrap-configured bus. The publisher and registration ports
remain transport-neutral, but listener annotations deliberately depend on greenrobot.
Replacing the backend also requires changing those annotations and their supported
semantics. The core never accesses a concrete bus, its builder or a global default bus.

ArchUnit enforces this boundary for all production classes, including Bukkit listeners and
other infrastructure code. Only `GreenrobotDomainEventPublisher`,
`GreenrobotDomainEventSubscriptions` and `bootstrap.config.AppConfig` may depend on
`EventBus` or `EventBusBuilder`. This is an explicit class allowlist, not a package-wide
exception. Consumers use `DomainEventPublisher` and `DomainEventSubscriptions`; native
`@Subscribe` annotations remain allowed.

## Commands and facts

An event is a fact: something that has happened, which any number of listeners may react to. A request to do
something is a command and goes through an inbound port instead, for example `QuestInteractionUseCase` from the
quest menus. Publishing a command as an event would nest the resulting events inside the command's dispatch, where
they are queued until the whole use case has returned.

## Publication and handler declarations

```java
private final DomainEventPublisher events;

public void recordAction(UUID player, BlockSource source) {
    events.publish(new BlockBrokenEvent(player, source));
}
```

Publication remains at the original point in each use case. For example, quest completion
updates its status before publishing completion, and reward listeners still run at that
point. No automatic retries or durable event log are introduced.

```java
@Component
@RequiredArgsConstructor
public class QuestProgressListener {
    private final QuestProgressRecorder progressRecorder;
    private final DomainEventSubscriptions subscriptions;

    @PostConstruct
    public void registerEvents() {
        subscriptions.register(this);
    }

    @PreDestroy
    public void unregisterEvents() {
        subscriptions.unregister(this);
    }

    @Subscribe
    public void onEntityKill(EntityKillEvent event) {
        progressRecorder.onEntityKill(
                event.getPlayer(), event.getSource(), event.getPosition());
    }
}
```

Handler methods are public, non-static, return `void` and accept one domain event.
Their classes and event types must also be public for the generated subscriber index.
Listeners register their own instance after dependency injection. Registration in
`@PostConstruct` uses that instance directly; no registrar replaces it with a Spring proxy.
Consequently event callbacks must not rely on proxy-based advice around the handler itself.
Use explicit service calls when a callback needs a separately advised operation.
The default thread mode is `POSTING`. Sticky events and other thread modes are not part
of Adventara's domain-event contract. In particular, greenrobot's `MAIN` mode is not a
Folia player or region scheduler.

Each listener injects `DomainEventSubscriptions`, registers itself in `@PostConstruct` and
unregisters itself in `@PreDestroy`. These hooks belong to the listener, including listeners
that already perform business cleanup. Unregister before cancelling owned tasks or draining
pending persistence work. No shared registrar, handler discovery helper or subscription
handle is required.

`@PostConstruct` runs after constructor injection. Events published earlier during bean
creation must not assume that all listeners are ready; plugin gameplay starts after the
Spring context has finished initialization. Objects constructed manually in tests explicitly
call the registration hook or register through the port.

## Native subscriber index

The Maven compiler runs greenrobot's annotation processor for production sources alongside
Lombok. It generates `AdventaraSubscriberIndex`, which bootstrap adds to the bus builder.
The index is generated from the native annotations, so it is not a manually maintained list.
It moves handler discovery to compilation; greenrobot still owns method lookup and event
dispatch. Tests use reflection where fixtures are not in the production index.

The production dependency is `org.greenrobot:eventbus-java:3.3.1`, included in the shaded
plugin. The Android artifact is not used. There is no direct Byte Buddy dependency or
runtime bridge generation. Mockito may independently use Byte Buddy in tests.

The index optimizes registration. This migration has no measured application-level
throughput or latency comparison with Guava; server performance also depends on the work
performed by individual handlers.

## Execution, concurrency and ordering

`POSTING` delivers an event in the producer's execution context. Depending on its source,
this may be a Folia region/entity thread or the database worker. Platform adapters
continue to dispatch Bukkit access explicitly to the owning player/entity scheduler.

Unlike Guava's default subscribers, native greenrobot `POSTING` does not lock a handler
across publisher threads. The same listener can execute concurrently for different players.
Mutable state therefore relies on existing cache, player-lifecycle and session coordination,
not on a bus-wide or handler-wide lock. An arbitrary asynchronous producer must not assume
that the event bus serializes updates for one player.

Nested publication is queued on the posting thread until the current event dispatch
finishes. A nested `publish` can return before its own handlers execute. Encounter outcome
acknowledgement remains necessary before persistence can snapshot a result. Independent
listeners must not rely on registration order for business prerequisites.

Subscriber failures are logged and isolated by the configured bus. One failed listener
must not stop delivery to the remaining listeners. Normal events with no subscribers do
not generate additional no-subscriber events. Domain-event processing uses neither sticky
storage nor greenrobot background execution.

## Registration ownership and shutdown

The registration port exposes `void register(Object listener)` and
`void unregister(Object listener)`. Both operations are idempotent: registering an active
listener does not duplicate delivery, and unregistering an absent listener has no effect.
The adapter delegates to the native bus without maintaining callback lists or dispatching
methods itself.

Listeners own their registration lifecycle. Existing `@PreDestroy` cleanup first unregisters
the listener and then performs business cleanup. Constructor dependencies determine the
order in which Spring destroys different beans. Encounter services retain their dependency
on the outcome listener so shutdown results can be published before that listener unregisters.

Objects created outside Spring register and unregister explicitly:

```java
subscriptions.register(listener);
try {
    publisher.publish(event);
} finally {
    subscriptions.unregister(listener);
}
```

Registering again after unregistering is supported. Tests of listener lifecycle invoke the
same hooks used by Spring rather than relying on automatic classpath registration.

Native unregistration prevents future event lookups and removes the listener from later
queued nested dispatches. It is not a barrier for a dispatch already in progress. A handler
captured in a native dispatch snapshot may still execute while another thread unregisters
it. Lifecycle shutdown must coordinate producers and outstanding tasks; the adapter does
not add a filtering bridge to change greenrobot's native behavior.

## Architecture and verification

ArchUnit permits the native subscription annotation in listener code while keeping the
concrete bus and transport configuration inside shared infrastructure and bootstrap.
Guava event imports and the removed custom annotation are no longer used by production
handlers. Ports and domain types remain independent of either backend.

Transport and listener lifecycle tests cover native registration, caller-thread delivery,
subtype matching, nested publication, handler failure isolation, repeatable unregistration,
concurrent publication and shutdown ordering. Existing feature tests cover quest/campaign transitions,
rewards, player lifecycle, encounters and presentation through the publication port.

See greenrobot's [subscriber index documentation](https://greenrobot.org/eventbus/documentation/subscriber-index/)
and [delivery thread documentation](https://greenrobot.org/eventbus/documentation/delivery-threads-threadmode/)
for the underlying backend behavior.
