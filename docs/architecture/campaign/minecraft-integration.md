# Minecraft menu integration

The `/campaigns` command and the campaign section tab open `CampaignOverviewMenu`, an
`AdventaraMenu`. The shared `MenuClickListener` cancels item movement and dispatches every
supported action through the owning player's scheduler. The old campaign controller, inventory
manager, item factory and dedicated click/close listeners have been removed.

## Data and rendering

`CampaignOverviewQuery` prepares status, teaser, completion counts and named requirements.
`CampaignPathQuery.pathOf(player, campaignId)` copies quest nodes in the exact YAML `quests:`
order. Missing definitions/statuses remain locked. `CampaignGuidanceQuery` supplies structured
next steps for the tracked campaign; `CampaignGuidancePresenter` remains a text consumer for
banner and sidebar summaries.

Card models use string icon keys and plain lore. Only menus resolve `Material` and render
Adventure components. `CampaignMenuTexts` keeps the English text in one place. Renderers
consume prepared view data; query composition and interactions belong to the menu collaborators.
Opening, filtering and paging never starts a campaign or accepts a quest.

## Overview and story details

The overview has **In progress**, **Available**, **Completed** and **Locked** tabs. Left-click
opens the story; right-click starts an available campaign or tracks an in-progress one. Locked
cards list named requirements and completion state. The tracked card includes its next step.

`CampaignDetailMenu` displays the story path above actionable guidance cards. Completed nodes
are emeralds, the current node a glowing compass, and later locked nodes show `???` without
quest-name spoilers or quest-detail links. Connections have no tooltip. Each path page uses four nodes and three chain separators in seven content columns.
Long paths have their own navigation controls. Guidance cards are limited to seven per page with navigation for
further steps.

Ready steps claim through the existing quest menu action, journal offers accept, active quest
steps toggle manual tracking, and Shift-left starts a route to an unfinished objective area.
NPC/dialogue steps start a route to the configured NPC; they never accept remotely.
`QuestDetailOpener` and `QuestGuidanceActions` are small shared UI contracts implemented by
quest adapters, so the renderer does not orchestrate quest lifecycle rules.

`CampaignMenuOpener` implements `StoryMenuOpener`. The journal button and hub banner open the
same tracked story view; the quest campaign link opens its owning story. Back returns to the
originating holder, preserving its filters and page. Reopening a campaign holder rebuilds its
prepared snapshot, so quest actions in a child view appear immediately after returning. No tracked campaign, loading, failed and
no-step states use dedicated cards rather than paginated text.

## Sidebar and wayfinding

`GuidanceSidebarPreference` stores the default-on switch in player PDC at
`adventara:story_sidebar`. Hub/story toolbar switches and `/adventara sidebar on|off` use the
shared `GuidanceSidebarControl` in player context. It changes only automatic story output;
manual quest pins are independent.

The sidebar title is the tracked story (otherwise "Tracked quests"). Below it come a short next
step built from the structured guidance step (`SidebarStepText`: "Talk to Farmer Elin",
"Claim: …", "New quest: …"; nothing when the step only says to continue an active quest), the
optional route, the story's active and ready quests and then the manual pins, separated by blank
lines. Ready quests take one "Ready to claim" line. `QuestSidebarLayout` keeps the 15-line budget
by capping goals evenly per quest ("+N more goals") and, for very small budgets, summarizing
quests ("+N more quests"); hidden pins stay pinned. Quest progress/status, campaign state/tracking, preference changes,
skill level-ups, encounter results and `PlayerLoadedEvent` request coalesced full refreshes on the player
scheduler. The tracker caches the computed `SidebarContent` (story, next step, quests, pins); a
wayfinding update only swaps the route line and reuses that cache, so walking does not recompute the
campaign path and guidance every second.

`bukkit.wayfinding.WayfinderService` owns one entity-scheduled route per player, refreshed every second. Repeating
the target toggles it off; another target replaces it. It stops at horizontal distance ≤4,
after 120 seconds, world change or logout. An initial target in another world shows that world's
name rather than a false distance. `Bearing` calculates horizontal distance and eight arrows
relative to Bukkit yaw without accessing a server (yaw 0 faces south and grows while turning
right, so a positive relative angle points right). Callers pass a feature-neutral
`WayfindingTarget`; campaign and quest menus map their `GuidanceLocation`s onto it.

`bukkit.actionbar.ActionbarArbiter` gives dialog output precedence over abilities and abilities
precedence over the wayfinder; recent ability output suppresses a wayfinder tick. While a
conversation is open, `DialogueActionbarBlocker` (an `ActionbarBlocker` in the dialogue adapter)
keeps abilities and the wayfinder off the action bar. Pausing output does not extend the route's
lifetime.

See [menu kit](../gui/menu-kit.md), [guidance](guidance.md) and
[manual verification](menu-verification.md).

The arbiter resolves its blockers lazily through `ObjectProvider`, which avoids a constructor
cycle through dialogue → NPC quest menu → quest details → wayfinder → arbiter → dialogue. `PlayerTaskCoalescer` uses identity tickets: an old session's
completion/retirement cannot release a newer session's refresh marker, and rejected scheduling
releases its ticket so refresh can retry.
