# Presentation and Feature Integrations

> Part of the [Quest Status documentation](index.md).

## Quest menus

`QuestGuiService` and `NpcQuestGuiService` combine status with quest definitions, requirements, campaign scope, and optional progress. Status controls the visual lifecycle state and which interaction the lifecycle will accept.

Missing status is handled by presentation as locked where a fallback is needed. Rendering itself does not mutate status.

## Sidebar tracking

`QuestTrackerService` permits pinning only quests whose cached status is `ACTIVE`. `QuestSidebarListener` removes a quest after `QuestReadyEvent`, because ready quests no longer have active objective progress.

The sidebar owns only presentation tracking. It cannot activate a quest or change its lifecycle status.

## Campaign integration

Campaigns affect status operations in two ways:

- activation asks the quest lifecycle to unlock eligible quests belonging to that campaign;
- quest completion is accepted only for standalone quests or quests in an `IN_PROGRESS` campaign.

The tracked campaign is a display choice and does not change quest status or playability.

`CampaignQuestViewService` pairs campaign quest definitions with their current statuses for campaign-specific displays.

## Achievements

Achievement requirement providers query completed quest keys through `getQuestsWithStatus`:

- total completed quests;
- completed fighting quests;
- completed quests containing wood objectives.

The providers resolve quest definitions when classification is required and skip missing definitions defensively.

Because the status cache can contain persisted deprecated definitions, consumers that require “currently playable only” semantics should explicitly intersect with `QuestService.getPlayableQuests()` rather than assuming the status service applies that filter.

## Status mutation boundary

`QuestStatusService.updateStatus` writes a status directly to the cache, marks
player data dirty, and publishes `QuestStatusUpdatedEvent`. It does not perform
the lifecycle transition checks or side effects for activating and completing a
quest.

Callers that need normal quest behavior should therefore use
`QuestLifecycleService` instead of writing statuses directly. This keeps
progress handling and semantic lifecycle events consistent.

## Read model guidance

Consumers should choose the narrowest query:

- one known quest: `getQuestStatus`;
- all quests in a state: `getQuestsWithStatus`;
- complete menu rendering: immutable map from `QuestStatusCache`;
- lifecycle transition: use `QuestLifecycleService`, not a direct status write.

Stable quest keys should cross feature boundaries. Display names should be resolved only in the presentation layer.
