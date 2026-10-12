# Campaign Guidance Queries

`CampaignGuidanceQuery` computes the next actionable steps of the player's tracked
campaign. It is a synchronous incoming port in `campaign.application.port.inbound`.
`CampaignGuidanceQueryService` coordinates cached reads and existing offer queries;
it does not activate quests, open dialogues, change tracking, grant rewards, start
encounters or publish events.

The campaign menu and Quest Journal consume this read model on opening and refresh.
The sidebar refreshes on relevant state and progress events; inventory views refresh
on opening and actions. The wayfinder polls only player position, once per second.

## Boundaries

The application uses these existing sources:

- `PlayerDataReadinessQuery`: the current login's readiness and generation;
- `PlayerCampaignStateReader`: cached campaign status and tracked selection;
- `CampaignRepository`: loaded definitions and ordered quest membership;
- `QuestCatalogQuery`, `QuestStatusQuery` and `QuestProgressQuery`: loaded quest
  definitions, cached status snapshots and objective progress snapshots;
- `NpcCatalogQuery`: the already-loaded NPC catalogue and display names;
- `DialogueQuestOfferQuery` and `NpcQuestOfferQuery`: actual reachable offers.

`PlayerCampaignStateReader` is the campaign feature's inbound read port,
implemented by `CampaignStateQueryService` over the `CampaignStateStore`. The
guidance application does not depend on the campaign cache or other infrastructure.

Dialogue selection, conditions and NPC requirements remain owned by their
existing queries. Guidance combines their results rather than duplicating their
rules or guessing availability from dialogue text.

## Result states

`CampaignGuidance` includes the login generation, a state, the optional tracked
campaign ID and an immutable ordered list of `CampaignGuidanceStep` values.

| State | Meaning |
|-------|---------|
| `LOADING` | Required player data is not ready, or the login changed during evaluation and the query must be repeated. |
| `FAILED` | The current login's loading or post-load processing failed. |
| `UNAVAILABLE` | The player has no active data-loading session. |
| `NO_TRACKED_CAMPAIGN` | No campaign is selected for tracking. Another running campaign is not selected automatically. |
| `AVAILABLE` | At least one actionable step was found. |
| `NO_STEPS` | A campaign is tracked, but no step can currently be derived. This also covers unknown definitions or a tracked campaign that is not in progress. |

A non-ready login skips catalogue and offer evaluation entirely. Missing quest
definitions or status entries are omitted; they do not become synthetic `LOCKED`
quests. An unknown or inactive tracked campaign never causes another campaign to
be used as a fallback.

## Step selection

| Quest state and reachable route | Guidance action |
|--------------------------------|-----------------|
| `READY` | Claim rewards through the existing journal completion action. |
| `ACTIVE` | Follow configured objective titles and current/required progress. |
| `UNLOCKED` and `DEFAULT` | Accept through the journal, including quests without an NPC. |
| Actual normal NPC unlock offer | Talk to that NPC to unlock and accept in one menu click. |
| Actual normal NPC acceptance offer | Accept at that NPC as an alternative to the journal. |
| Actual dialogue acceptance offer for a locked quest | Follow the NPC dialogue and explicitly accept its offer. |
| `COMPLETED` | No further step for this quest. |

An unlocked dialogue-only quest does not acquire journal access. Guidance only
recommends dialogue acceptance for locked quests, even when a reachable choice for an
`UNLOCKED` quest contains `ACCEPT_QUEST`. This rule dates from a lifecycle limitation:
dialogue acceptance used to return without activating `UNLOCKED` quests.
`QuestInteractionUseCase.acceptFromDialogue` now activates them, so guidance could
offer that route as well; the guidance query has not been changed yet.

Normal NPC-menu offers are reachable when no dialogue is selected, or when the
selected dialogue explicitly offers a reachable `OPEN_QUESTS` choice.
`NpcQuestOfferQueryService` asks `DialogueQuestMenuQuery` using the same captured
player state as requirement evaluation. Only visible, action-free navigation is
followed; hidden choices, unselected dialogues and state-changing actions do not
create menu access. Quest scope, availability and requirements still apply.
This also supports existing server dialogue definitions that open the NPC menu
instead of exposing direct `ACCEPT_QUEST` choices.

The NPC catalogue is visited once per query in stable ID order. Offers are
restricted to the tracked campaign and their real NPC. Each configured NPC name
is copied verbatim. There is no enum-style reformatting and no fabricated contact
for a missing NPC definition.
If a known NPC has no display name, its actual ID is used as the label, matching
the existing quest view's fallback.

Steps are ordered by:

1. Ready quests, then active quests, then reachable new offers.
2. Quest order in the campaign definition within each group.
3. Journal acceptance before NPC alternatives; NPCs retain stable ID order.

The first step is the highlighted step. All valid alternatives remain in the
list, while identical quest/action/NPC routes are deduplicated. Campaign list
order resolves ties; it never bypasses conditions or implies a new progression
rule. Progress comes from the existing trackers, without recomputation or writes.

## Snapshots and execution context

The query reads only in-memory catalogues and caches and may run on any thread.
It performs no YAML reload, database operation or scheduler dispatch. It copies
the output into immutable values: no mutable `Quest`, `Campaign`, `NpcDefinition`
or tracker reaches the caller. Platform output still belongs to the player
adapter and its owning execution context.

The readiness generation is checked both before and after composition. A known
logout or rejoin during evaluation discards the old steps. If the new generation
is already ready, the discarded calculation is represented as `LOADING` for that
new generation so the caller can repeat it rather than use stale data.

Individual cache snapshots are not a transaction across all features. Conditions,
tracking and progress can change after a result is returned. The actual quest or
dialogue action must therefore revalidate its current rules. Guidance reserves
neither an offer nor a session, and is calculated on request rather than each tick.

See [player data readiness](../playerdata/readiness.md),
[dialogue offer selection](../dialogue/selection-and-conditions.md) and
[campaign lifecycle](lifecycle.md).

The visible menu integration is described in [Minecraft menus](./minecraft-integration.md).
Use the [manual verification checklist](./menu-verification.md) for Paper/Folia testing.

## Locations and the story path

`CampaignGuidanceContact.location` contains an optional `GuidanceLocation(world, x, y, z)`
from the configured `NpcCatalogQuery` definition. `CampaignGuidanceObjective.area` copies
an optional kill-objective `QuestArea` center. Areas are horizontal; their synthetic Y is zero
and navigation/arrival ignores height. Absent locations produce no waypoint action.

`CampaignPathQuery` returns immutable `CampaignPath` / `CampaignPathNode` values in YAML quest
order with player status, campaign name and chapter label. It reads campaign definitions and
quest inbound ports only. The presentation hides locked names rather than changing these data.
The GUI maps structured guidance actions to cards; banner, sidebar and overview-preview text use the presenter.
