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
    port/                 Public outbound capability interfaces
      inbound/            Public incoming use-case interfaces
    service/              Use-case coordination, where needed
  bukkit/adapter/         Minecraft implementations and technical helper classes
  infrastructure/         Persistence and other external implementations
```

`dialogue.domain.model.DialogueAction` is a domain action vocabulary. Configuration
parsing may map to it, but domain dialogue choices must never import configuration beans.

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

The NPC presentation port lives in `npc.application.port.outbound`; its snapshots, results and
coordination remain in `npc.application`. Delivery coordination now lives in
`delivery.application.service`, with inventory access in `delivery.application.port.outbound`.

## Incoming ports and an existing use case

Incoming ports live **only** in `<feature>.application.port.inbound`, and outgoing ports
live **only** in `<feature>.application.port.outbound`. Nothing sits directly in
`<feature>.application.port`, which only groups the two directions. There is no second
wrapper for an existing capability. An incoming port describes what a caller can accomplish, whereas
an outgoing port describes what the use case needs from an external system.
Implementations of incoming ports belong to the application, implementations of
outgoing ports to adapters. Domain rules do not reference either application package.

Delivery illustrates the direction:

```mermaid
flowchart LR
    A["Bukkit interaction adapter"] --> B["QuestDeliveryUseCase · incoming port"]
    B --> C["QuestDeliveryService · application"]
    C --> D["PlayerItemGateway · outgoing port"]
    E["BukkitPlayerItemGateway · outgoing adapter"] -. implements .-> D
    C --> F["Quest rules and immutable domain values"]
```

The interaction adapter snapshots the NPC/player identity and invokes the delivery
use case in the owning player context. The use case checks the quest and coordinates
item removal through `PlayerItemGateway`. The inventory adapter creates and examines
Minecraft item stacks; the application works with item keys and delivery results.
Partial submissions retain the existing progress semantics. The domain describes
requirements and progress, without knowing the inventory or its scheduler.

For encounters, `EncounterStartUseCase`, `EncounterSessionControl`, `EncounterSessionQuery` and
`EncounterSessionTermination` are the incoming session ports. `EncounterSessionService` and
its package-private wave/session runtimes live in `encounters.application.service`.
`EncounterDefinitionSource` reads the immutable validated catalogue supplied by
`EncounterRegistry`; the use case does not depend on the concrete loader or registry.
`EncounterEntitySpawner`, `EncounterStartFeedback` and `EncounterOutcomePublisher`
are outgoing ports. The spawner is implemented in `encounters.bukkit.adapter`; the start feedback
is an infrastructure adapter that publishes `EncounterStartAnsweredEvent`.
The outcome implementation remains an infrastructure event bridge: it acknowledges
result application, rather than merely acknowledging publication.

An incoming event adapter can live in `infrastructure.listener` when it processes
neutral events. A Bukkit listener lives in `bukkit`; it captures live values during
the original event. Commands follow the same rule. Neither type should pass live
entities to application or query a removed entity later from its UUID.

## Existing boundaries and migration exceptions

The following choices are intentional and concrete; they do not exempt an entire
feature from the domain/application dependency rules:

| Existing boundary | Classification and remaining migration |
| --- | --- |
| `delivery.application.port.outbound.PlayerItemGateway` | Outgoing inventory capability, reused directly. |
| `encounters.application.port.outbound.EncounterEntitySpawner` | Outgoing spawning/removal capability; adapters own all live access. |
| Root `PlatformTaskScheduler`, `TaskHandle` | Shared neutral execution/cancellation contracts retain their public package for compatibility. `bukkit.BukkitPlatformTaskScheduler` is the existing outgoing adapter. A shared-package migration must update all feature consumers together. |
| `encounters.application.service.EncounterSessionService` | The sole application exception for depending on `PlatformTaskScheduler`, exclusively for `scheduleAsync` wave delays/timeouts. ArchUnit still forbids player, region and global dispatch here. Remove this exception when shared background scheduling is separated from platform dispatch; do not create an encounter-only scheduler duplicate. |
| `encounters.infrastructure.cache.persistence.EncounterPersistenceService` | Implements `PlayerDataPart`, through which `playerdata` loads, saves and unloads it. Encounter use cases only see `EncounterStatusStore`; `FeatureBoundaryRulesTest` allows no other access to encounter infrastructure except `EncounterDefinitionRegistrar` for the plugin entry point. |
| `playerdata.lifecycle.PlayerLoadCoordinator` | Neutral login-generation guard, reused by encounter coordination and the encounter notification listener to reject stale work. No Minecraft access is introduced through it. `PlayerDataBoundaryRulesTest` keeps the rest of the lifecycle (`PlayerDataPersistenceService`, loader, unloader) private to `playerdata`; see [player data lifecycle](./playerdata/lifecycle.md). |
| `quest.infrastructure.log.persistence.QuestLogPersistenceService` | Implements `PlayerDataPart` for quest statuses, objective progress and reward claims, through which `playerdata` loads, saves and unloads them. The quest application only sees `QuestLogRepository` and the repositories; `FeatureBoundaryRulesTest` allows no other access to quest infrastructure. |
| `campaign.infrastructure.log.persistence.CampaignLogPersistenceService` | Implements `PlayerDataPart`, through which `playerdata` loads, saves and unloads it. Campaign use cases only see `CampaignLogRepository` and `CampaignStatusRepository`; `FeatureBoundaryRulesTest` allows no other access to campaign infrastructure. |
| `questui.bukkit.adapter.NpcQuestMenuAdapter` | Implements the `NpcQuestMenuPort` of `dialogue` over `NpcQuestMenus`; `dialogue` does not know the quest menus. |
| `dialogue.bukkit.listener.NpcListener` | Reads the NPC marker through `npc.bukkit.NpcKeys`; `FeatureBoundaryRulesTest` allows no other access to `npc.bukkit`. |
| `bukkit.gui` (menu kit, hub), `bukkit.actionbar`, `bukkit.wayfinding` | Shared, feature-independent platform code. Features plug in from their `bukkit` layer through `MenuOpener`, `HubBannerProvider`, the `bukkit.gui.navigation`/`guidance` contracts and `ActionbarBlocker`, and map their locations onto `WayfindingTarget`; `MenuKitBoundaryRulesTest` forbids these packages any feature dependency. See [menu kit](./gui/menu-kit.md). |
| `blocktracker.infrastructure.persistence.BlockPersistenceCoordinator` | Owns the dedicated I/O executor and its Spring destruction callback (final flush, retry, shutdown barrier). The application only sees `PlacedBlockSync.requestSync()`; `FeatureBoundaryRulesTest` allows no other access to blocktracker infrastructure. |
| `blocktracker.bukkit.LoadedChunkInitializer` | Startup hook called once from `Adventara.onEnable` after the database migration, to track chunks that were loaded before the plugin was enabled. It only calls `ChunkTracking`; no other class outside the feature touches `blocktracker.bukkit`. |
| `skills.infrastructure.cache.persistence.SkillPersistenceService` | Implements `PlayerDataPart`, through which `playerdata` loads, saves and unloads it. Skill use cases only see `SkillStore`; `FeatureBoundaryRulesTest` allows no other access to skill infrastructure. |
| `skills.application.port.outbound.PassiveEffectPort` | Outgoing capability implemented by `skills.bukkit.adapter.passive.BukkitPassiveEffectAdapter`; the bukkit rule exempts exactly this adapter package. |
| `achievement.infrastructure.cache.persistence.AchievementPersistenceService` | Implements `PlayerDataPart`, through which `playerdata` loads, saves and unloads it. Achievement use cases only see `AchievementStateStore`, `AchievementDefinitionSource` and `AchievementRequirementProvider`; `FeatureBoundaryRulesTest` allows no other access to achievement infrastructure. |
| `exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService` | Implements `PlayerDataPart`, through which `playerdata` loads, saves and unloads it. Exploration use cases only see `DiscoveryStore`; `FeatureBoundaryRulesTest` allows no other access to exploration infrastructure. |
| Native greenrobot `@Subscribe` / `ThreadMode` | Deliberate listener metadata exception. Transport operations still use event ports. |

Other features that have not yet gained `application` packages keep their existing
layout. Moving them is a feature migration, not a reason to relax the rules for
already migrated domain/application packages. New capability coordination must follow
the convention immediately.

## Execution and outcomes

Platform adapters own player/entity/region scheduler dispatch. Application code must
not call `PlatformTaskScheduler` to perform platform work. The exact temporary exception
for encounter background delays is described below. Neutral classification does
not require a scheduler change.

A stage represents actual completion when an operation may be deferred. Synchronous
calculations and cache lookups retain direct results. A completion callback has no implicit player/region ownership. Scheduler acceptance
alone does not prove execution: a player may disconnect before an accepted task runs.
Adapters must distinguish unavailable recipients from failures and actual successful
completion. Login-generation checks prevent old work from reaching a new login.

Synchronous inventory ports (`PlayerItemGateway`, `InventoryRewardPort`) require the
caller to establish the player context. `NotificationSender` follows that same rule;
its Bukkit driver owns dispatch. Asynchronous NPC, passive-effect and encounter entity
ports accept calls from any thread and own their dispatch themselves. These choices are
part of each contract, rather than an assumption that every interface is Folia-safe.

Interfaces document execution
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

`shared.application.port.outbound.DomainEventPublisher` publishes domain facts.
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

## Identifiers as value objects

Quest identifiers use the record `QuestId` (`quest.domain.model`), campaign identifiers the
record `CampaignId` (`campaign.domain.model`), NPC identifiers the record `NpcId`
(`npc.domain.model`), objective keys the record `ObjectiveKey`
(`quest.domain.model.objective`) and dialogue identifiers the record `DialogueId`
(`dialogue.domain.model`) and encounter identifiers the record `EncounterId`
(`encounters.domain.model`) instead of `String`. An objective key is unique only within its
quest, so it is used together with a `QuestId`, for example as the key of the per-quest progress
and milestone maps. Ports, services, caches, events and other features'
models (campaign quest lists, quest requirements and objectives, dialogue sessions and encounter
conditions, encounter statuses and sessions, deliveries, guidance, quest menus and the sidebar)
all pass these types, so one kind of id cannot
be confused with another or with an objective, item or dialogue id.

World identifiers use the record `WorldId` (`shared.domain.model`), which wraps the world UID.
Player and world UUIDs have the same Java type, so a `UUID` parameter could silently receive the
wrong one; `WorldId` makes the mix-up a compile error in ports, services, caches, events and DAOs
(for example `ExplorationDao.insertAll(UUID player, WorldId worldId, ...)`). Player identifiers
stay plain `UUID`s; there is no `PlayerId`.

Plain strings exist only at the edges, where `of(...)` and `value()` convert:

| Edge | Where the conversion happens |
|------|------------------------------|
| Quest YAML | `QuestMapper`, `RequirementFactory` and `ObjectiveFactory` (quest ids, objective keys and the `npc` property), after validation. Validators work on the raw config, so a blank id is reported as a configuration error instead of throwing. |
| NPC YAML | `NpcDefinitionMapper` converts `id` after checking for blank and duplicate ids on the raw `NpcEntryConfig`. An NPC's `dialogues` references stay strings in `NpcDefinition` (npc must not depend on the dialogue domain); `InMemoryDialogueDefinitionSource` converts them to `DialogueId`. |
| Encounter YAML | `EncounterMapper` converts `id` after validation. Validators work on the raw config, so a blank id stays a configuration error. |
| Dialogue YAML | `DialogueMapper` converts `id` after validation, and the encounter ids of `START_ENCOUNTER` choices and encounter conditions. `DialogueRegistry` passes the catalogue's encounter ids to the validator as strings. |
| Campaign YAML | `CampaignMapper` converts campaign and quest ids after validation. `CampaignValidator` works on the raw config, so a blank id is reported as a configuration error. |
| Worlds (Bukkit) | Listeners and adapters wrap `World.getUID()` or `Chunk.getWorld().getUID()` with `WorldId.of(...)`. `PlatformTaskScheduler.executeAt` keeps its `UUID` signature, so callers convert there. |
| Database | jOOQ DAOs call `value()` when writing and filtering, `of` when reading. `WorldRepositoryJooqImpl` takes a `WorldId` and unwraps it with `value()` for the `worlds.uuid` column; the DAOs pass `WorldId` on. |
| Bukkit | Commands, item/player data (`QuestPinStorage`), the NPC entity marker (`NpcKeys.npcId`, kept as string inside `BukkitNpcPresentationAdapter`) and the feature-neutral menu kit (`bukkit.gui`, e.g. `StoryMenuOpener.openStory`) keep strings; the quest, campaign and NPC adapters convert. |
| Achievements, notifications | Their generic string identities stay (`AchievementTarget.CampaignId`, notification `subjectId`); listeners pass `value()`. |

`toString()` of the records returns the raw value (`WorldId` returns the UUID text), so log
messages and player-facing text are unchanged.

Comparing an id record with a `String` compiles but is always false (`equals`, `contains`,
`Map.get`, AssertJ `isEqualTo`). When migrating further identifiers, run Error Prone's
`CollectionIncompatibleType` and `EqualsIncompatibleType` checks once over main and test code to
find such calls, and search tests for assertions against string literals, which Error Prone does
not see.

## Architecture checks

`PortsAndAdaptersRulesTest` checks:

- public interfaces in `application.port` subpackages;
- no classes directly in `application.port`; only the `inbound` and `outbound` subpackages are allowed;
- interfaces named `Port` or `Gateway` placed under `application.port`;
- classes whose names end in `PersistenceService` are concrete classes, not interfaces;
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
- incoming port implementations belong to the application;
- no player, region or global dispatch from application packages;
- no application dependency on the platform scheduler except the documented encounter timer.

The existing `LayerDependencyRulesTest` separately protects domain independence,
application/adapter boundaries, and cache and persistence responsibilities.
The checks import production classes only; test doubles may implement ports wherever
they are useful to tests.

## What the core may use

`CoreDependencyRulesTest` lists every package that the `domain` and `application` packages of all features may use.
Everything else fails the build, so a library or Bukkit/Paper cannot slip in by accident:

| Layer         | Allowed                                                                                     |
|---------------|---------------------------------------------------------------------------------------------|
| `domain`      | Java, Lombok (including its SLF4J logger), other `domain` packages and `DebuggableEvent`       |
| `application` | The same, plus Spring, other `application` packages, `PlatformTaskScheduler`, `TaskHandle`, `GuiTextFormat` and `playerdata.lifecycle` |

A service that needs cleanup implements `AutoCloseable` instead of using `@PreDestroy`: Spring calls `close()` on such a
bean at the same point of the shutdown. The only library exception is `blocktracker.domain.TrackedChunk`, which may use fastutil's primitive int sets.
A new feature is covered without any change. To use something new in the core, prefer an outbound port with an adapter;
extend the list only on purpose.

## Dependencies between features

`FeatureDependencyRulesTest` keeps the dependencies between features in one direction, without exceptions:

- In every layer, a feature may only use the features before it in `Features.FEATURE_ORDER`. This also
  rules out cycles. `shared`, `jooq` and the root types `PlatformTaskScheduler`, `TaskHandle` and `GuiTextFormat` are
  available to everyone; `Adventara`, `PluginShutdown` and `bootstrap` may use everything.
- A new top-level package needs a place in that order.

The order from first to last: `blocktracker`, `playerdata`, `debug`, `gameplay`, `bukkit`, `npc`,
`encounters`, `exploration`, `skills`, `quest`, `dialogue`, `campaign`, `achievement`, `delivery`,
`questui`, `notification`.

Screens that combine several features belong to the last feature they show or to their own one.
`questui` holds the quest journal, details, NPC quest menu and sidebar, because they show quests together
with campaigns and deliveries.

To avoid a violation, move the type to the earlier feature, or let the earlier
feature declare an outbound port that the later one implements, as `ActionExperiencePort` does.

`FeatureBoundaryRulesTest` limits what a feature may use of another one: domain values, application models
and inbound ports. Outbound ports may be implemented but not called. The few deliberate accesses to
services or adapters are listed in the test with their reason.

## Player-data hooks

`playerdata` depends on no feature; `PlayerDataBoundaryRulesTest` enforces this. It owns the contracts
(`PlayerDataPart`, `PlayerLoadParticipant`, `PlayerSessionEndParticipant`) and each feature implements them in its own
infrastructure, delegating to its inbound ports. `PluginShutdown` only sees these contracts.
See [player data lifecycle](./playerdata/lifecycle.md#how-a-new-feature-takes-part).
