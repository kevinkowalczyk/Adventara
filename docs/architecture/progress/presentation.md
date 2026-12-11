# Presentation Integration

> Part of the [Quest Progress documentation](index.md).

The progress subsystem supplies objective state and events. Minecraft-facing components decide where and how that state appears.

## Quest menu

`QuestJournalService` combines five sources:

- campaign scope determines which quest keys are visible;
- quest status supplies lifecycle state;
- quest definitions supply names, objectives, and requirements;
- the campaign catalog supplies the owning campaign and its story order;
- progress supplies counters for active quests.

`QuestCardModel` turns each combined view into a short card (overall progress bar and the first
objectives); `QuestDetailModel` lists every objective with its own bar. `QuestJournalMenu` only
renders these models. Progress therefore does not decide whether the journal shows the story, all
campaigns, side quests, or everything.

This split is useful because filtering is a campaign/UI concern, while objective counters are reusable data. The trade-off is that the journal service must compose several subsystems before rendering.

## NPC quest menu

`NpcQuestMenuService` restricts NPC offers to the player's current quest scope and builds a `QuestView` for each offer. It reads the relevant `QuestProgress` tracker and converts an absent tracker to an empty objective map. For active deliveries it asks `DeliveryReadinessQuery` how many items the player carries ("You carry 8 / 12 Oak Log").

NPC requirements and display names remain NPC/quest concerns. Progress contributes only current objective amounts.

## Sidebar tracker

`QuestSidebarListener` reacts to progress-domain events:

- `ProgressUpdatedEvent` redraws the affected quest;
- `QuestStatusUpdatedEvent` (including `READY`) redraws the sidebar, which then skips quests that are no longer active;
- `QuestCompletedEvent` removes the quest from the tracked list.

The listener resolves the quest definition by stable key and delegates rendering to `QuestTrackerService`. The progress service remains independent of Paper scoreboard APIs.

`QuestTrackerService` uses `PlayerTaskCoalescer` with the `QUEST_SCOREBOARD`
channel to merge pending redraw requests for each player. The callback rebuilds
the entire sidebar from the current pinned quests and progress cache, so updates
to different quests are included in the same redraw. Pinning and removal run as
individual player-entity tasks; only rendering is coalesced. Removing the last
pinned quest hides the sidebar during that redraw. Logout clears the tracker and
coalescer registration, and callbacks check player and tracker identity before
rendering to avoid updating a replacement session.

`QuestPinStorage` keeps the manual pins in pin order in the player's persistent data
container (`adventara:sidebar_pins`). Every pin change writes them; `PlayerLoadedEvent`
restores them once quest data is loaded, skipping quests that are unknown, no longer
active or ready, or do not fit. Nothing is written before that restore, so an early
redraw cannot erase stored pins.

`PlayerQuestTracker` owns pinned definitions in insertion order and builds
Adventure component lines. Missing cached progress is shown as zero. Capacity
counts a quest heading, its objectives, and separators between quests; there is
no reserved trailing blank line. Definitions are resolved again during refresh,
and removed definitions are unpinned.

`QuestSidebar` owns the scoreboard output. Each row has a stable internal ID and
a separate component display name, allowing identical objective text and blank
rows to coexist. The objective hides numeric scores, which are used only to order
rows. Refreshes update changed rows and remove unused rows instead of clearing
the entire scoreboard. When the sidebar is hidden, it restores the scoreboard
that was active before it was shown, provided the player still uses the quest
scoreboard. A scoreboard installed by another feature is left intact.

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
2. obtain objective state from `QuestProgressQuery`;
3. treat missing progress as an empty map;
4. resolve stable keys to display text outside the progress package;
5. subscribe to progress events only when live refresh is required;
6. never depend on the live `QuestProgress` tracker; the query only returns snapshots.
