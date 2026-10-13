# Minecraft Menu Integration

> Part of the [Campaign System documentation](index.md).

## Command and controller

The Paper command `/campaigns` accepts players only and delegates to `CampaignGuiController`. The controller obtains one menu instance per player from `CampaignGuiManager`, renders current state, and opens the inventory.

The manager removes its menu reference when the inventory closes. This avoids retaining player-specific Bukkit inventory objects after use.

## Read-only view construction

`CampaignGuiService` converts definitions and cached player state into immutable records:

```text
CampaignMenuView
├── CampaignGuidancePresentation (tracked campaign)
└── CampaignSectionView per status
    └── CampaignEntryView
        ├── identity and display text
        ├── status
        ├── tracked marker
        ├── quest count
        └── unmet requirement names
```

Missing player status is rendered as `LOCKED`. Requirements are shown only for locked campaigns, and referenced campaign IDs are resolved to display names when possible.

Building the view does not mutate campaign state. This is important because opening or refreshing an inventory must not unlock, start, or select anything.

## Layout and pagination

The inventory uses four rows in this order:

1. `IN_PROGRESS`;
2. `AVAILABLE`;
3. `LOCKED`;
4. `COMPLETED`.

Each row has a status header and up to eight campaign entries. One page index is shared across all status sections, and the toolbar provides previous, next, and page-information items.

A separate **Next steps** toolbar item shows a bounded preview of the highlighted
step. Opening it switches the same inventory holder to a guidance detail page.
Text lines are wrapped, including unbroken long names, and paginated independently
of campaign cards. Each detail page uses a central paper item with bounded lore,
previous/next navigation and a return button. Reading or paging these hints does
not publish a campaign or quest interaction.

Only available and in-progress entries are selectable. Locked and completed campaigns remain visible but cannot publish interaction events.

## Click flow

```text
InventoryClickEvent
        │
        ├─ reject bottom inventory, air, null, and non-left clicks
        ├─ handle pagination locally
        └─ selectable campaign
                │
                ▼
       CampaignInteractionEvent
                │
                ▼
        CampaignListener
          ├─ AVAILABLE   -> activate
          └─ IN_PROGRESS -> track
                │
                ▼
          rebuild menu view
```

Inventory movement is cancelled for the campaign menu. Each accepted click opens a debug correlation scope before entering the controller, allowing resulting events and transitions to share one trace identifier.

The controller redraws after synchronous event handling, so the player immediately sees the new status or tracked marker.

## Item presentation

`CampaignItemFactory` uses Kyori `Component` text and status-specific materials and colors:

| Status        | Campaign item | Color  |
|---------------|---------------|--------|
| `LOCKED`      | iron door     | red    |
| `AVAILABLE`   | writable book | yellow |
| `IN_PROGRESS` | compass       | green  |
| `COMPLETED`   | emerald       | aqua   |

The tracked campaign receives an enchantment glint. Lore contains description, status, quest count, interaction hint, and unmet requirements where applicable.

## Guidance view boundary

`CampaignGuiService` queries `CampaignGuidanceQuery` through its incoming port and
builds a `CampaignMenuView`. A stateless `CampaignGuidancePresenter` produces plain,
immutable strings shared with the Quest Journal. The renderer receives these values;
it neither queries services nor publishes events. `CampaignGuidanceTextLayout`
wraps all steps and objective lines for the existing `Pagination` abstraction.
Technical text wrapping stays in the presentation adapter.

`QuestJournalService` builds journal cards; the journal's "Next steps" button shows
the highlighted step and opens `QuestGuidanceMenu`, which pages the presenter's text
(a transition until the campaign detail view with clickable steps replaces it).
Hidden-dialogue filtering is unchanged: a reachable dialogue offer can be explained
without exposing its full card before acceptance. The campaign hub banner
(`CampaignHubBanner`) shows the tracked campaign, its quest progress and the
highlighted step. The journal sorts the tracked campaign's quests first, using
`CampaignCatalogQuery` for the owning campaign and its story order.

The campaign menu's opening and click handling dispatch through
`PlatformTaskScheduler.executeForPlayer`; the journal uses the shared menu kit
(see [menu kit](../gui/menu-kit.md)), whose listener runs clicks in the player's
context only while the clicked menu is still open. A snapshot is refreshed on
request rather than each tick.

See [manual menu verification](./menu-verification.md) for the server checks that
complement the platform-free service/view and architecture tests.

## Architectural boundary

The renderer never calls lifecycle transitions directly. The controller publishes a semantic interaction event for a selectable campaign card, and the listener applies status-aware rules. This keeps Paper inventory code replaceable and ensures the same lifecycle validation protects interactions from future UIs or commands.

The trade-off is an additional event hop, but synchronous dispatch keeps refresh behavior deterministic.
