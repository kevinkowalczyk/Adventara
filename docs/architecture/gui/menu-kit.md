# Menu kit

The hub, quest journal/details, NPC quests, campaign overview/story details, skills and
achievements share one kit in `io.github.kevinkowalczyk.adventara.bukkit.gui`. Their old inventory-specific
click and close listeners have been removed; `MenuClickListener` dispatches all kit actions.

## Packages

| Package | Classes | Purpose |
|---|---|---|
| `bukkit.gui` | `AdventaraMenu`, `MenuAction`, `ClickKind`, `MenuHint`, `MenuClickListener`, `MenuLayout`, `Page`, `Pagination` | Base `InventoryHolder` (54 slots; subclasses describe slots in `draw()`, `render()` redraws everything at once, unset slots show frame), per-click slot actions whose labels become hints, the only click/drag/close listener and the shared layout: header row 0 (hub slot 0, sub-tabs 1-4, section tabs 5-8), content rows 1-4 × columns 1-7 (28 slots), toolbar row 5 (back 45, ◀ 48, page 49, ▶ 50, close 53; 46/47/51/52 menu-specific). |
| `bukkit.gui.style` | `MenuColor`, `StatusStyle`, `MenuTheme`, `MenuItems`, `MenuSounds`, `MenuFeedback` | Color tokens and the status palette (ready gold `★`, active aqua `➜`, available white `✦`, locked gray `◇`, done green `✔`), shared items (frame without tooltip, back/close/page buttons, tabs, icons without attribute lines), sounds and action-bar answers (`MenuFeedback` is a bean that claims the action bar through the arbiter). |
| `bukkit.gui.lore` | `Lore`, `LoreLine`, `LoreSegment`, `LoreBuilder`, `LoreRenderer` | Tooltips as plain data: 32-character wrapping, ten-cell progress bars (`▰▰▰▱▱▱▱▱▱▱ 3 / 10`), no double blank lines, click hints last. Only the renderer creates components. |
| `bukkit.gui.navigation` | `MenuTarget`, `MenuOpener`, `MenuNavigator`, `MenuTabs`, `StoryMenuOpener`, `QuestDetailOpener` | Navigation between menus without knowing the features. |
| `bukkit.gui.guidance` | `QuestGuidanceActions`, `GuidanceSidebarControl`, `GuidanceSidebarTexts`, `GuidanceDisplayStatusQuery`, `GuidanceDisplaySnapshot` | Contracts that let story menus, hub and sidebar use quest actions, the sidebar switch and the wayfinder line. Changes are announced through `shared.domain.events.GuidanceDisplayStatusChangedEvent` and `quest.domain.events.tracking.GuidanceSidebarPreferenceChangedEvent`. |
| `bukkit.gui.hub` | `HubMenu`, `HubMenuOpener`, `AdventaraCommand`, `SidebarSubcommand`, `HubBannerProvider`, `HubBanner` | `/adventara` (alias `/adv`): hub with story banner and one tile per section, `help`, `sidebar on|off|toggle`; collects `AdventaraSubcommand` beans, admin ones under `admin`. |
| `bukkit.actionbar` | `ActionbarArbiter`, `ActionbarPriority`, `ActionbarBlocker` | Admission for dialog, menu feedback, ability and wayfinder messages in that priority order; menu feedback (`MenuFeedback` bean) holds the action bar for three seconds so it stays readable, the others for one; an ability countdown waits at most one second behind higher priorities; features can hold the action bar through an `ActionbarBlocker` (e.g. `DialogueActionbarBlocker` during a conversation). |
| `bukkit.wayfinding` | `WayfinderService`, `WayfindingTarget`, `Bearing`, `WayfinderTexts` | One action-bar route per player (see [campaign integration](../campaign/minecraft-integration.md#sidebar-and-wayfinding)). Callers map their locations onto `WayfindingTarget`. |

## Feature boundary

The kit, `bukkit.actionbar` and `bukkit.wayfinding` never depend on a feature
(`MenuKitBoundaryRulesTest`). Features plug in from their
`bukkit` layer:

- a `MenuOpener` bean per section (`QuestJournalOpener`, `CampaignMenuOpener`, `SkillsMenuOpener`,
  `AchievementsMenuOpener`) opens the menu and supplies the hub tile's short summary;
- `CampaignHubBanner` implements `HubBannerProvider` for the story banner and opens tracked story
  details. `CampaignMenuOpener` also implements `StoryMenuOpener`.
- Quest adapters implement `QuestDetailOpener` and `QuestGuidanceActions`, keeping path-node
  navigation and existing quest interactions behind small UI contracts.
- `GuidanceSidebarPreference` implements `GuidanceSidebarControl`; the shared kit never imports
  the tracking feature.

`MenuNavigator` resolves openers lazily through Spring's `ObjectProvider`, so menus and openers
can depend on the navigator without a cycle.

## Clicks and execution

While a kit menu is the top inventory, `MenuClickListener` cancels every click (including shift,
double-click collecting, number keys and off-hand swaps) and every drag, so no item moves in
either inventory. Only left, right and shift-left clicks on the menu itself are dispatched: the
slot's handler runs through `PlatformTaskScheduler.executeForPlayer`, and only if the same menu
is still the player's open inventory then. Close events call `AdventaraMenu.onClose`.

Menus are created, rendered and used only in the viewer's context; there is no per-player menu
registry. Sub-menus (e.g. quest details) keep a reference to their parent for the back button.

## Texts

Player-facing texts are English and kept together per menu (`QuestMenuTexts`, constants in
`HubMenu`, `CampaignMenuTexts`, `SkillMenuTexts`, `AchievementMenuTexts`, the openers and
`MenuFeedback`), so they can move into a message file later.

## Skills and achievements

`SkillOverviewMenu` and `SkillDetailMenu` consume Bukkit-free models from
`skills.bukkit.menu.card`. The overview centers Combat, Mining, Woodcutting and Farming in
row 2; its total-level item occupies row 1. Details put abilities in row 1 and a skill-wide
`SnakeLayout` in rows 2–4, columns 1–7. This leaves 15 level nodes per page rather than the
legacy 29-node layout, which occupied the new header and ability row. The initial page contains
the player's current level. Slot 46 returns to All skills; slot 51 cycles ability pages when
more than seven are configured. Slot 45 returns to the hub in both views.

`AchievementMenu` has category windows of four sub-tabs in header slots 1–4. Category-window
arrows use toolbar slots 47 and 51, so they never overwrite global section tabs; content paging
still uses 48–50. Slot 46 cycles All, In progress, Blocked and Unlocked (left forward, right
backward). The unlock/rank summary occupies row 1, leaving 21 cards in rows 2–4. Its counts refer
to the full catalogue. Cards preserve category icons; stored unlocks add rank color and glint.

`MenuKitBoundaryRulesTest` keeps all quest, campaign, skill and achievement card packages free
of Bukkit, Paper and Adventure types. Card icons are string keys, resolved by thin menu code.
`AchievementPresentationRulesTest` requires the new `AdventaraMenu` contract and forbids query,
store and scheduler dependencies in its renderer. Event/load refreshes remain in the controller.
