# Quest menus

The quest journal, the quest detail view and the NPC quest menu are built on the shared menu kit
(`bukkit.gui`, see `docs/architecture/gui/menu-kit.md`). Quest lifecycle decisions stay in the
application layer; the menus only prepare views and call its inbound ports.

## Components

- `card` – platform-free models: `QuestCardModel` (short cards for journal and NPC menu),
  `QuestDetailModel` (detail view), `QuestCardOrdering` (sort order) and `QuestMenuTexts`
  (all player-facing texts). Unit-tested without a server.
- `journal.QuestJournalService` reads `PlayerQuestScopeQuery`, `QuestStatusQuery`,
  `CampaignCatalogQuery` and `QuestViewAssembler` and returns cards and details.
- `journal.QuestJournalMenu`, `QuestDetailMenu` are `AdventaraMenu`s; they
  only render prepared models and bind slot actions. `QuestMenus` creates them.
  Guidance and the campaign link use the shared `StoryMenuOpener` to open story details;
  `QuestDetailOpener` exposes quest details to story path nodes.
- `QuestMenuActions` performs the clicks shared by all quest menus and answers each with an
  action-bar message and a sound.
- `journal.QuestJournalOpener` plugs the journal into the hub and the header tabs.

## Interaction

| Click | Journal | NPC menu |
|---|---|---|
| Left | open details | open details |
| Right | pin / unpin (active or pinned quests); active quests of the tracked story are on the sidebar automatically, glint and say "On sidebar with your story", and offer no toggle | same |
| Shift-left | accept (available) / claim (ready) | accept (also locked quests this NPC unlocks) / claim / deliver |

Accepting and claiming call `QuestInteractionUseCase`: `interact` (journal) or `interactAtNpc` (NPC
menu). The outcome is read back from `QuestStatusQuery` to choose the feedback. A completed quest
is answered later by `RewardFeedbackListener`, once its rewards were handed out. If the use case throws,
`QuestMenuActions` logs it, gives the feedback for the resulting status and redraws the menu. Tracking reports a
`TrackingResult` through a callback in the player's context.

## Execution

The generic `MenuClickListener` cancels every click and drag while a kit menu is open and runs
the slot action through `PlatformTaskScheduler.executeForPlayer`, only if the menu is still the
player's open inventory. Menus hold no per-player registry; each opening creates a new holder.
