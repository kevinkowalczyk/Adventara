# Presentation Integration

> Part of the [Quest Progress documentation](README.md).

The progress subsystem supplies objective state and events. Minecraft-facing components decide where and how that state appears.

## Quest menu

`QuestGuiService` combines four sources:

- campaign scope determines which quest keys are visible;
- quest status supplies lifecycle state;
- quest definitions supply names, objectives, and requirements;
- progress supplies counters for active quests.

It passes this combined view to `QuestGuiMenu`. Progress therefore does not decide whether the menu shows current, current-campaign, all-active, or standalone quests.

This split is useful because filtering is a campaign/UI concern, while objective counters are reusable data. The trade-off is that the GUI service must compose several subsystems before rendering.

## NPC quest menu

`NpcQuestGuiService` restricts NPC offers to the player's current quest scope and builds a `QuestView` for each offer. It reads the relevant `QuestProgress` tracker and converts an absent tracker to an empty objective map.

NPC requirements and display names remain NPC/quest concerns. Progress contributes only current objective amounts.

## Sidebar tracker

`QuestSidebarListener` reacts to progress-domain events:

- `ProgressUpdatedEvent` redraws the affected quest;
- `QuestReadyEvent` removes the quest from the active sidebar.

The listener resolves the quest definition by stable key and delegates rendering to `QuestTrackerService`. The progress service remains independent of Paper scoreboard APIs.

## Milestone and ready notifications

`NotificationListener` consumes `ObjectiveProgressMilestoneEvent` and `QuestReadyEvent`. It resolves quest and objective keys to display names and delegates Kyori component construction and delivery to the notification subsystem.

Milestone thresholds are selected by the progress domain, but wording, colors, titles, and queueing are presentation responsibilities.

## Why events and pull-based reads are both used

Presentation uses two complementary integration styles:

- events tell live components that something changed;
- service reads provide the complete current state needed to render a menu.

Events alone would force every UI to maintain a duplicate projection. Pulling on every gameplay event would tightly couple the service to UI code. Combining both keeps transient updates responsive while menus can always rebuild from authoritative cached state.

## Extension guidance

When adding another presentation:

1. obtain visible quest keys from the appropriate scope/lifecycle service;
2. obtain objective state from `QuestProgressService`;
3. treat missing progress as an empty map;
4. resolve stable keys to display text outside the progress package;
5. subscribe to progress events only when live refresh is required;
6. never mutate `QuestProgress` from presentation code.
