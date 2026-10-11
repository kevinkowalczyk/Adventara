# Menu kit

All rebuilt menus (hub, quest journal, quest details, NPC quests, campaign overview and story
details) share one small kit in `de.htwsaar.stl.adventara.bukkit.gui`. Skill and achievement menus
remain reachable through their existing controllers until their migration.

## Building blocks

| Class | Purpose |
|---|---|
| `MenuColor`, `StatusStyle`, `MenuTheme` | Platform-free color tokens and the shared status palette (ready gold `★`, active aqua `➜`, available white `✦`, locked gray `◇`, done green `✔`); `MenuTheme` maps tokens to Adventure colors. Features map their own status enums onto `StatusStyle`. |
| `lore.Lore`, `LoreLine`, `LoreSegment`, `LoreBuilder` | Tooltips as plain data: 32-character wrapping, ten-cell progress bars (`▰▰▰▱▱▱▱▱▱▱ 3 / 10`), sections without double blank lines and click hints that always come last (left, right, shift). Unit-tested; no Bukkit. |
| `lore.LoreRenderer` | Turns lore into components without the default italic style. |
| `MenuItems` | Frame panes without tooltip, back/close/page buttons, tabs and icons (attribute lines hidden). A disabled page button is plain frame. |
| `MenuSounds`, `MenuFeedback` | Quiet open/click/page/success/error sounds and action-bar answers; every action answers. |
| `MenuAction`, `ClickKind`, `MenuHint` | What a slot does per click. Each binding carries its hint label, so hints are generated from the handled clicks. |
| `AdventaraMenu` | Base `InventoryHolder` (54 slots). Subclasses describe slots in `draw()`; `render()` redraws everything at once, unset slots show frame. |
| `MenuClickListener` | The only click/drag/close listener for kit menus (see below). |
| `MenuLayout` | Header row 0 (hub button slot 0, sub-tabs 1-4, section tabs 5-8), content rows 1-4 × columns 1-7 (28 slots), toolbar row 5 (back 45, ◀ 48, page 49, ▶ 50, close 53; 46/47/51/52 menu-specific). |
| `MenuTarget`, `MenuOpener`, `MenuNavigator`, `MenuTabs` | Navigation between top-level menus without knowing the features. |
| `StoryMenuOpener`, `QuestDetailOpener`, `QuestGuidanceActions` | Narrow story/quest navigation and actions supplied by feature adapters; shared kit has no feature imports. |
| `GuidanceSidebarControl` | Player-context switch supplied by the quest tracking adapter; used by the hub, command and story details. |
| `ActionbarArbiter` | Admission for dialog, ability and wayfinder messages, in that priority order. |
| `hub.HubMenu`, `HubMenuOpener`, `HubCommand`, `HubBannerProvider` | `/adventara` (aliases `/menu`, `/journal`): story banner and one tile per section. |

## Feature boundary

The kit never depends on a feature (`MenuKitBoundaryRulesTest`). Features plug in from their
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
`HubMenu`, `CampaignMenuTexts`, the openers and `MenuFeedback`), so they can move into a message file later.
