# Ports and adapters conventions

Applications coordinate use cases through contracts they own. Domain types represent
rules and state; adapters translate technical data and execute external operations.
Existing neutral service and repository contracts should be reused rather than wrapped
in a duplicate interface. Legacy features are migrated incrementally.

## Packages and dependency direction

```text
<feature>/
  domain/                 Rules, state and neutral domain contracts
  application/
    port/                 Public outbound interfaces
    service/              Use-case coordination, where needed
  bukkit/adapter/         Minecraft implementations and technical helper classes
  infrastructure/         Persistence and other external implementations
```

Ports may use domain values, neutral application requests/results and Java types. They
must not expose Bukkit, Paper, Vault, Adventure components, SQL/jOOQ, Spring or concrete
infrastructure/cache types. This applies to generic arguments such as
`CompletionStage<List<Player>>` as well as direct parameters and return values.

Services coordinating feature capability ports belong to `application`. Shared event
publication and subscription also serve legacy core services outside `application`;
using these communication contracts alone does not relocate an entire feature. A technical adapter may
still be a Spring bean, including a legacy `@Service`; its implementation of an outbound
port distinguishes it from a coordinating use case. Adapters do not depend on concrete
Spring application service classes. Application dependencies point inward or toward
neutral contracts, never toward concrete adapters.

The NPC presentation port lives in `npc.application.port`; its snapshots, results and
coordination remain in `npc.application`. Delivery coordination now lives in
`delivery.application.service`, with inventory access in `delivery.application.port`.

## Execution and outcomes

Platform adapters own player/entity/region scheduler dispatch. Application code must
not call `PlatformTaskScheduler` to perform platform work. Neutral classification does
not require a scheduler change.

A stage represents actual completion when an operation may be deferred. Synchronous
calculations and cache lookups retain direct results. Interfaces document execution
context, failure outcomes, partial success and repeatability. No automatic retry should
be introduced for side effects without a safe idempotency strategy.

ArchUnit cannot prove owner-region access, actual completion, idempotency or quality of
Javadoc. These remain requirements for functional tests and review.

Notification data, ordering and outcome policies live in `notification.application`.
The existing `NotificationSender` is its outbound port. Its synchronous contract is
called from the recipient context established by `notification.bukkit.adapter.NotificationManager`;
that driver also schedules elapsed-time continuations. The application coordinator selects
messages only when invoked by the driver and does not dispatch platform tasks itself.
This keeps burst prioritization and session cancellation independent of message rendering.

## Domain event publication and subscription

`shared.application.port.DomainEventPublisher` publishes domain facts.
`DomainEventSubscriptions` exposes `void register(Object)` and `void unregister(Object)`
for native annotated listener objects. The marker
`shared.domain.DomainEvent` keeps the public event contracts independent of the transport.

Production publishers use the publication port. Listeners deliberately use greenrobot's
native `org.greenrobot.eventbus.Subscribe` annotation, including legacy core services
outside `application`. This is a narrow exception for declaration metadata: concrete
`EventBus`, builders and transport operations still belong to shared infrastructure and
bootstrap. There is no custom annotation or generated runtime translation bridge.

Both greenrobot adapters share the bootstrap bus configured with a build-generated
subscriber index. Native `POSTING` delivery runs on the publishing thread with isolated
handler failures and queued reentrant publication. Concurrent publishers may invoke the
same listener at once; unlike Guava, the transport does not serialize handler invocations.
Existing player, cache and session coordination owns mutable state. Bukkit access still
requires the correct Folia context. No scheduler switch or retry is introduced by the bus.

Each listener injects the registration port, registers itself in `@PostConstruct` and
unregisters itself first in `@PreDestroy` before its business cleanup. Objects created
outside Spring explicitly invoke the lifecycle hooks or the registration port. There is no
automatic registrar or subscription-handle abstraction. Registering an active listener and
unregistering an absent listener are idempotent. Native unregistration is not a barrier for
an in-progress dispatch snapshot; shutdown coordinates remaining producers.

See [Domain event transport](./domain-events.md) for usage, index generation and lifecycle
details.

## Architecture checks

`PortsAndAdaptersRulesTest` checks:

- public interfaces in `application.port`;
- interfaces named `Port` or `Gateway` placed under `application.port`;
- neutral port dependencies, including signature and generic types;
- neutral event ports and domain types, with a narrow native annotation exception for listeners;
- outbound implementations under `bukkit.adapter` or `infrastructure`;
- services coordinating feature capabilities placed in the application; shared event
  wiring and port implementations are excluded from that migration rule;
- no Guava event dependencies in production features;
- concrete greenrobot transport confined to shared infrastructure and bootstrap;
- native subscription handlers use the supported posting-thread execution mode;
- no service-orchestration contracts in outbound ports;
- no concrete Spring service dependencies in adapter packages;
- no platform scheduler dispatch from application packages.

The existing `LayerDependencyRulesTest` separately protects domain independence,
application/adapter boundaries, cache and persistence responsibilities, and domain cycles.
The checks import production classes only; test doubles may implement ports wherever
they are useful to tests.
