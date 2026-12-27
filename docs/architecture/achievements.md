# Achievements

Achievement identity is a stable YAML string key. Category, rank, presentation,
requirement type and threshold are independent of that identity. Definitions
and registry views are immutable and deterministic.

## Structure

The feature follows the ports-and-adapters layout of quests and campaigns.

| Layer | Contents |
| --- | --- |
| `domain` | Definitions, requirements, player state, progress keys, events and the pure `AchievementEvaluator`, which reads the catalogue through `AchievementDefinitionLookup`. |
| `application.port.inbound` | `AchievementOverviewQuery` (menu), `AchievementProgressRecorder` (listener: `recordAction`, `recordBlockAction`, `observeSource`), `AchievementLoadCompletion` (`AchievementPlayerLoadParticipantAdapter`) and `AchievementDefinitionQuery` (notifications). |
| `application.port.outbound` | Outgoing `AchievementDefinitionSource`, `AchievementStateStore` and `AchievementRequirementProvider`. |
| `application.service` | `AchievementProgressService`, `AchievementOverviewService`, `AchievementDefinitionQueryService` and the package-private `AchievementSourceProgress`. |
| `application.model` | `AchievementOverview`, `AchievementEntry`, `AchievementDisplayStatus`. |
| `infrastructure` | Definition pipeline, `AchievementRegistry` (source), `AchievementCache` (store), database and persistence, requirement providers and the event listener. |
| `bukkit` | Menu, controller and `AchievementMenuCoordinator`, which owns player-thread dispatch. |

The providers read other features only through their public ports: `QuestStatusQuery`,
`QuestCatalogQuery`, `PlayerCampaignStateReader`, `SkillLevelQuery` and `DiscoveredStructureQuery`.
`QuestAchievementTraits` holds the fighting and wood quest classification shared by the
providers and the progress listener. `AchievementBoundaryRulesTest` and `FeatureBoundaryRulesTest` guard these boundaries.

## Definition loading

SnakeYAML reads raw configuration beans containing strings, integers and lists.
The parser applies the [shared parsing rules](./definition-loading.md). It does not construct domain objects.

A missing or empty `achievements.yml` means [no achievements](./definition-loading.md#optional-sources).

AchievementConfigValidator checks all semantic fields, provider coverage,
quest/campaign references and prerequisite references and cycles. It collects
[problems](./definition-loading.md#validation) with achievement IDs and field paths. A validation failure prevents mapping
and registry publication; the existing plugin initialization failure handler logs
the error and disables the plugin.

Only validated configuration enters AchievementConfigMapper. It creates immutable
definitions containing concrete AchievementRequirement records. Specific conditions
carry enum values or source-specific target wrappers; aggregate conditions carry
only their threshold. Constructors enforce positive thresholds and non-null typed
targets for callers outside the configuration pipeline. A specific quest or campaign
always requires one completion. The YAML format, validation rules and stored data
remain unchanged.

## Requirement evaluation

Concrete conditions are nested records grouped by their measurement source in
QuestRequirements, CampaignRequirements, SkillRequirements, StructureRequirements,
BlockRequirements and EntityRequirements. The containers cannot be instantiated;
the nested records retain their own typed fields and constructor invariants.

AchievementRequirement is a sealed domain interface. Its isMet(AchievementContext)
method evaluates a condition without reading services, caches, configuration or
live Minecraft objects. The default implementation compares the measured progress
with requiredProgress(). progressKey() identifies the source and typed target needed
for evaluation; requiredProgress() also supplies the threshold for presentation.
These metadata methods keep provider dispatch and GUI progress independent of the
concrete record type.

| Configured source | Aggregate condition | Specific condition |
| --- | --- | --- |
| FIGHTING_QUEST_COMPLETED | QuestRequirements.Fighting | — |
| WOOD_QUEST_COMPLETED | QuestRequirements.Wood | — |
| QUEST_COMPLETED | QuestRequirements.Completed | QuestRequirements.SpecificQuest |
| QUEST_CATEGORY_COMPLETED | — | QuestRequirements.InCategory |
| CAMPAIGN_COMPLETED | CampaignRequirements.Completed | CampaignRequirements.SpecificCampaign |
| SKILL_LEVEL | — | SkillRequirements.Level |
| STRUCTURE_DISCOVERED | StructureRequirements.Discovered | StructureRequirements.OfType |
| BLOCK_BROKEN | BlockRequirements.Broken | BlockRequirements.OfType |
| ENTITY_KILLED | EntityRequirements.Killed | EntityRequirements.OfType |

AchievementContext defensively copies a map of AchievementProgressKey measurements.
It accepts only nonnegative values. A measured zero represents an empty source;
requesting an absent measurement throws instead of treating an unread source as
zero. It contains no services, player objects or mutable player state.

Providers receive measurement keys rather than requirements. They read the canonical
source value or distinct identities without interpreting thresholds.
AchievementSourceProgress dispatches to the registered provider and reconciles
load-time observations using an identity union or the greatest known value.
AchievementEvaluator checks prerequisites, prepares contexts and invokes
requirement.isMet(context). It traverses dependent achievements and requests
measurements through a callback, without reading caches or publishing events.
AchievementProgressService invokes the evaluator inside AchievementStateStore.withPlayer,
which runs under the existing player coordination monitor and hands out the live player state. It supplies reconciled measurements and applies each accepted unlock
immediately, including its timestamp, dirty tracking and events. The evaluator
uses the live unlock-ID view, so subsequent dependents see the applied transition.
This preserves event order and lets source or transition failures propagate;
evaluation does not defer all unlocks until the entire cascade has been measured.

Each cascade lazily creates and memoizes one immutable context per measurement key.
Different thresholds reuse that context. Stored unlocks and unmet prerequisites
are checked before measuring a source, so a blocked dependent does not access its
provider. Dependents skipped for missing prerequisites can be reconsidered after
another achievement unlocks in the same cascade. Overview creation separately
memoizes numeric progress for display and never invokes isMet() or unlocks anything.

## Progress and unlocks

Providers read quest/campaign statuses, synchronized skill levels and distinct
structure discoveries. Those sources remain authoritative and are not copied
into persistent achievement counters. Eligible block breaks and attributed kills
use cumulative AchievementStatisticKey counters restricted to action types and
action targets. AchievementProgressKey identifies measurements for indexing,
evaluation and transient source observations; it is never persisted. Several
achievement thresholds share one measurement. Aggregate action counters update
alongside concrete targets; skill and category measurements have no aggregate.
Without any configured achievement the service drops actions and observations, so
nothing is counted or stored; achievements added later start their counters at zero.
The recorder exposes separate recordAction, recordBlockAction and observeSource
operations, so derived source observations cannot create action counters.

The cache has 64 coordination monitors. Every operation on one player's mutable
achievement state, including snapshotting, replacement, first unlock and removal,
uses the same monitor. Other players can progress independently, apart from
brief contention when they select the same monitor. No event bus serialization
or universal Minecraft main thread is assumed.

Events select definitions through a type/target index. Evaluation reads each
measurement once per cascade. An eligible first transition records the UTC
instant, marks the common player dirty version and emits AchievementUnlockedEvent.
Dependent achievements are reconsidered in that cascade. Later reads, GUI opens,
repeated evaluation and restoring existing unlocks do not emit another unlock.
Historical unlocks remain valid when source progress decreases or definitions
change.

## Coordinated persistence

AchievementPersistenceService participates in the existing
PlayerDataPersistenceService lifecycle. Prepared loads query the database on
the shared `DatabaseWorker` and defer cache publication until the shared
session-generation check succeeds. All player-data parts must load successfully
before they are published. Post-load database preparation runs outside the session
guard so a join or leave cannot wait for database work. The short in-memory
achievement reconciliation uses the coordinator's current-session guard, without
depending on an online player scheduler.

Inputs received before reconciliation are buffered in arrival order. Cumulative
actions apply on top of the loaded counters. Immutable source facts from this
unfinished load merge with canonical identities to avoid losing an observed
completion to an older snapshot or counting overlap twice. These temporary facts
are not a second persisted source. Failed initial loads keep pending inputs for
a later successful load and expose a failure state to the menu.

Autosave, leave and shutdown use the common dirty-version and retry contract.
Shutdown (`saveAll`) saves every cached player whose achievements are loaded or changed. An entry
created by a load that has not published yet, or by early input, is skipped, so no empty placeholder
overwrites stored achievements. Each player is attempted even if another one fails.
Immutable achievement snapshots contain unlocks and cumulative statistics.
Migration V9 stores UTC instants as ISO-8601 strings and uniquely keys each unlock
by player and achievement ID. Transactional saves preserve first timestamps,
upsert monotonic counters, and retain historical IDs without a current definition.
AchievementStatisticCodec translates typed action keys at the database boundary.
The stored requirement-type names and wildcard spelling "*" remain compatible
with existing rows; this refactor requires no schema migration.

## Player presentation

`AchievementMenu` extends `AdventaraMenu`. It renders immutable `AchievementOverview` data,
Bukkit-free `AchievementCardModel` values and navigation state. `AchievementMenuController`
reads `AchievementOverviewQuery` and keeps event/load refresh coordination in the existing
`AchievementMenuCoordinator`, using `PlatformTaskScheduler.executeForPlayer`. The kit's single
listener cancels item movement and dispatches supported actions. Close operations compare the
exact holder; pending updates cannot mutate replacement menus.

The shared header keeps hub/section navigation and four category sub-tabs. Categories include
All; extra categories are paged independently through toolbar buttons 47/51. The status switch
at 46 cycles All, In progress (prerequisites met), Blocked and Unlocked in both directions.
In progress sorts by progress ratio descending, with definition order, title and ID tie-breaks.
Category choices remain available regardless of active status. Filters reset content paging.

An unlock/rank summary fills content row 1 and counts the whole catalogue; rows 2–4 contain 21
cards per page. Each category maps to a vanilla item key (book, map, pickaxe, compass, sword,
or paper fallback). Locked/blocked cards keep their category icon with a gray title. Only a
stored unlock grants rank color and glint, even if the measured threshold was already reached.

`AchievementEntry.prerequisiteTitles` is an immutable list resolved by `AchievementOverviewService`
from definitions in stable prerequisite-ID order. Missing historical definitions fall back to
the actual ID. Descriptions and prerequisite names wrap through `LoreBuilder`; cards show clamped progress,
prerequisite names and persisted unlock dates as `12 Oct 2026`, with English months and the
server's local `ZoneId`. UTC instants in persistence stay unchanged.

Rendering cannot unlock an achievement or query the database. Loading, failed loads,
unavailability and empty results have separate displays, with global navigation still available.
`AchievementPresentationRulesTest` requires the new kit base and rejects port/store/scheduler
access from the renderer. `MenuKitBoundaryRulesTest` enforces Bukkit-free card packages.

New unlock events enter the existing notification manager at HIGH priority.
Configured display names and ranks use safe MiniMessage placeholders; sound and
rank labels are configurable. Its existing FIFO, queue bounds, display gaps and
player scheduler apply. There is no durable notification outbox or replay of
historical unlocks.

These adapter changes do not establish Folia compatibility for unrelated plugin
features or enable folia-supported. Visual behavior and actual region ownership
still require a live Paper/Folia server check.
