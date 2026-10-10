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

Services coordinating outbound ports belong to `application`. A technical adapter may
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

## Domain event publication

`shared.application.port.DomainEventPublisher` is the shared outbound publication
contract. Shared event contracts live under `shared`, rather than reviving the
reserved legacy technical `events` root. `shared.domain.DomainEvent` marks domain facts; `PlayerEvent` extends it so
existing player-related events retain their original payloads and subscriber identities.

`GuavaDomainEventPublisher` adapts the existing `EventBus`. Publication remains on the
calling thread, with the existing subscriber-failure isolation and reentrant event queue.
There is no scheduler switch, asynchronous dispatch or automatic retry. A nested publish
can return before its subscribers execute: Guava drains the nested event after the current
subscriber completes.

`GameplayProgressService` now uses the event port. Legacy infrastructure listeners and
services may still use the EventBus directly; this change does not migrate every feature
or introduce a new transport.

## Architecture checks

`PortsAndAdaptersRulesTest` checks:

- public interfaces in `application.port`;
- interfaces named `Port` or `Gateway` placed under `application.port`;
- neutral port dependencies, including signature and generic types;
- outbound implementations under `bukkit.adapter` or `infrastructure`;
- coordinating Spring services placed in the application, excluding port implementations;
- no concrete Guava event transport in application packages;
- no service-orchestration contracts in outbound ports;
- no concrete Spring service dependencies in adapter packages;
- no platform scheduler dispatch from application packages.

The existing `LayerDependencyRulesTest` separately protects domain independence,
application/adapter boundaries, cache and persistence responsibilities, and domain cycles.
The checks import production classes only; test doubles may implement ports wherever
they are useful to tests.
