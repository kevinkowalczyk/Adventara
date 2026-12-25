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
| `NpcQuestDirectory` | playable quests offered or received by an NPC | NPC menu, campaign offer query |
| `QuestStatusQuery` | read-only status snapshots | achievements, campaign, dialogue, delivery, menus |
| `QuestStatusInitializer` | `LOCKED` rows for newly configured quests | `QuestPlayerLoadParticipantAdapter` |
| `QuestStatusAdministration` | admin override that bypasses the lifecycle | `QuestStatusCommand` |
| `QuestProgressQuery` | read-only objective-count snapshots | delivery, guidance, journal, sidebar |
| `QuestProgressRecorder` | apply gameplay facts and deliveries; the log moves quests to `READY` | progress listeners, delivery |
| `QuestInteractionUseCase` | journal, NPC and dialogue interactions | quest menus, dialogue |
| `QuestUnlockUseCase` | automatic unlocking | campaign, skills, player loading |

| Outbound port | Adapter |
| --- | --- |
| `QuestDefinitionSource` | `InMemoryQuestDefinitionSource` (validated YAML snapshot) |
| `QuestLogRepository` / `QuestStatusRepository` | `QuestLogCache` / `QuestStatusDao` (progress is saved by the quest log persistence service through `QuestProgressDao`) |
| `CampaignQuestPlayability` | `CampaignQuestPlayabilityAdapter` (campaign feature) |
| `RequirementContextSource` | `SkillRequirementContextSource` (skill feature) |

`RequirementContextSource` returns a complete `RequirementContext` instead of skill
snapshots because `quest.application` must not depend on the skills feature.

The application services (`QuestCatalogService`, `QuestStatusQueryService`,
`QuestStatusMaintenanceService`, `QuestProgressService`, `QuestLifecycleService`)
implement the inbound ports. Pure rules stay in the domain: the `QuestLog` aggregate
(`quest.domain.log`) holds one player's statuses, objective progress and [reward claims](../rewards/index.md#reward-claims),
and their lifecycle rules; `MilestonePolicy` holds the progress milestones and `Quest`
is an immutable value built by `QuestMapper`. The
progress listeners in `quest.infrastructure.listener` translate domain events into
use-case calls. The admin commands in `quest.bukkit` and the player-facing screens in `questui`
(journal, details, NPC quest menu, sidebar) only use inbound ports.

Player load and save go through `QuestLogPersistenceService`, which is migrated together
with `playerdata`.
`QuestBoundaryRulesTest` and `FeatureBoundaryRulesTest` enforce these boundaries.
