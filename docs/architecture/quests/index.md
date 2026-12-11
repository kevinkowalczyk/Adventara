# Quest Definitions and Delivery Objectives

This section documents how quest YAML is loaded into validated runtime models
and how item-delivery objectives connect NPC inventory interactions to quest
progress.

## Pages

- [Definition loading and mapping](definitions.md)
- [Delivery objective flow](delivery-objectives.md)
- [Reward delivery through ports and adapters](../rewards/index.md)

The German [quest authoring guide](../../quests/overview.md) is intended for
server operators and content authors. These pages focus on implementation
boundaries and design decisions.

## Ports and adapters

The quest feature follows the [ports and adapters conventions](../ports-and-adapters.md).
Ports are cut by caller role rather than one interface per method:

| Inbound port | Purpose | Main callers |
| --- | --- | --- |
| `QuestCatalogQuery` | immutable quest definitions (`getQuest` returns `Optional`) | most features |
| `NpcQuestDirectory` | playable quests offered or received by an NPC | NPC menu, offer query |
| `NpcQuestOfferQuery` | actionable default-quest offers of an NPC | campaign guidance |
| `QuestStatusQuery` | read-only status snapshots | achievements, campaign, dialogue, delivery, menus |
| `QuestStatusInitializer` | `LOCKED` rows for newly configured quests | `PlayerDataLoader` |
| `QuestStatusAdministration` | admin override that bypasses the lifecycle | `QuestStatusCommand` |
| `QuestProgressQuery` | read-only objective-count snapshots | delivery, guidance, journal, sidebar |
| `QuestProgressRecorder` | apply gameplay facts and deliveries | progress listeners, delivery |
| `QuestInteractionUseCase` | journal, NPC and dialogue interactions | event listener, dialogue |
| `QuestUnlockUseCase` | automatic unlocking | campaign, skills, player loading |
| `QuestReadinessUseCase` | `ACTIVE -> READY` after the last objective | event listener |

| Outbound port | Adapter |
| --- | --- |
| `QuestDefinitionSource` | `InMemoryQuestDefinitionSource` (validated YAML snapshot) |
| `QuestLogRepository` / `QuestStatusRepository` | `QuestStatusCache` / `QuestStatusDao` |
| `QuestProgressStore` | `QuestProgressCache` (removals are persisted by the next player save) |
| `CampaignQuestPlayability` | `CampaignQuestPlayabilityAdapter` (campaign feature) |
| `RequirementContextSource` | `SkillRequirementContextSource` (skill feature) |
| `QuestSourceCatalog` | `BukkitQuestSourceCatalog` |

`RequirementContextSource` returns a complete `RequirementContext` instead of skill
snapshots because `quest.application` must not depend on the skills feature.

The application services (`QuestCatalogService`, `QuestStatusQueryService`,
`QuestStatusMaintenanceService`, `QuestProgressService`, `QuestLifecycleService`)
implement the inbound ports. Pure rules stay in the domain: the `QuestLog` aggregate
(`quest.domain.log`) holds one player's statuses and the status lifecycle, `MilestonePolicy` the progress milestones and `Quest`
is an immutable value built by `QuestMapper`. `QuestLifecycleEventListener` and the
progress listeners in `quest.infrastructure.listener` translate domain events into
use-case calls. Bukkit menus, the tracker and commands only use inbound ports.

Player load and save still go through `QuestStatusPersistenceService` and
`QuestProgressPersistenceService`; they are migrated together with `playerdata`.
`QuestBoundaryRulesTest` enforces these boundaries.


## Read-only NPC quest offers

`quest.application.port.inbound.NpcQuestOfferQuery.findOffers` discovers ordinary
`DEFAULT` quest offers for one player and NPC. The application query uses the
existing NPC offer index, the current visible campaign/standalone scope and one
immutable dialogue-condition snapshot. It does not treat index membership as
proof that a requirement is met, and it omits quests with no loaded status.

The result separates actions:

- `UNLOCK_AT_NPC`: a locked quest's requirements pass with this NPC context and
  the NPC quest menu is reachable. An explicit click there unlocks and accepts
  the quest; querying an offer does not change its status.
- `ACCEPT_FROM_JOURNAL`: an indexed, visible `DEFAULT` quest is already unlocked;
  the existing journal action can accept it even if this NPC selects a dialogue.
- `ACCEPT_AT_NPC`: the same unlocked quest can additionally be accepted through
  the reachable NPC quest menu.

Active, ready and completed quests are not new acceptance offers. Dialogue-only
acceptance is supplied by the separate dialogue offer query. The NPC menu is
reachable when no dialogue is selected, or when `DialogueQuestMenuQuery` finds a
visible `OPEN_QUESTS` route in the selected conversation. The route query uses
the same condition snapshot and follows only action-free navigation. Selecting
a dialogue without such a route still suppresses NPC-menu recommendations.

`QuestRequirementEvaluator` applies the existing `Requirement.isMet` rules to an
immutable `RequirementContext`. The NPC lifecycle and offer query share this
all-requirements decision; skill values are `SkillSnapshot` records. The lifecycle
builds its context through `RequirementContextFactory`; the offer query deliberately
reuses the dialogue `ConditionContext` snapshot so dialogue selection and requirement
evaluation see the same state. This prevents
preview and actual NPC unlocking from developing different requirement rules.
The lifecycle retains its existing status transitions and event ordering. Queries
are synchronous, cache-only and perform no mutations or platform scheduling;
callers must check player-data readiness before presenting campaign guidance.
