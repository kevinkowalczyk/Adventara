# Presentation and Feature Integrations

> Part of the [Quest Status documentation](index.md).

## Quest menus

`QuestJournalService` and `NpcQuestMenuService` combine status (`QuestStatusQuery.allFor`) with quest definitions, requirements, campaign scope, and optional progress. Status controls the visual lifecycle state and which interaction the lifecycle will accept.

Missing status is handled by presentation as locked where a fallback is needed. Rendering itself does not mutate status.

## Sidebar tracking

`QuestTrackerService` permits pinning only quests for which `QuestStatusQuery.isActive` holds and reports the outcome as a `TrackingResult` (`PINNED`, `UNPINNED`, `NOT_ACTIVE`, `NO_ROOM`, `UNKNOWN_QUEST`), which the menus show on the action bar. `QuestSidebarListener` removes a quest after `QuestReadyEvent`, because ready quests no longer have active objective progress.

The sidebar owns only presentation tracking. It cannot activate a quest or change its lifecycle status.

## Campaign integration

Campaigns affect status operations in two ways:

- activation asks the quest lifecycle to unlock eligible quests belonging to that campaign;
- quest completion is accepted only for standalone quests or quests in an `IN_PROGRESS` campaign.

The tracked campaign is a display choice and does not change quest status or playability.

## Achievements

Achievement requirement providers query completed quest keys through `QuestStatusQuery.keysWithStatus`:

- total completed quests;
- completed fighting quests;
- completed quests containing wood objectives.

The providers resolve quest definitions when classification is required and skip missing definitions defensively.

Because the status cache can contain persisted deprecated definitions, consumers that require “currently playable only” semantics should explicitly intersect with `QuestCatalogQuery.playableQuests()` rather than assuming the status query applies that filter.

## Status mutation boundary

Other features only receive `QuestStatusQuery`; they cannot write statuses. Normal
quest behavior goes through the lifecycle use cases (`QuestInteractionUseCase`,
`QuestUnlockUseCase`, `QuestReadinessUseCase`), which keep progress handling and
semantic lifecycle events consistent. `QuestStatusAdministration` exists only for the
admin command and intentionally skips those side effects.

## Read model guidance

Consumers should choose the narrowest query:

- one known quest: `QuestStatusQuery.statusOf`;
- all quests in a state: `QuestStatusQuery.keysWithStatus`;
- complete menu rendering: `QuestStatusQuery.allFor`;
- lifecycle transition: use a lifecycle use case, not a direct status write.

Stable quest keys should cross feature boundaries. Display names should be resolved only in the presentation layer.
