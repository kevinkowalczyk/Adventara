# Selection, Conditions, and Progress Integration

> Part of the [NPC Dialogue System documentation](index.md).

## Runtime model

`Dialogue` contains a stable ID, a start node key, a node map, a priority, and optional conditions. Each `DialogueNode` contains text and ordered choices. A `DialogueChoice` contains its text, either a next node or an action, and optional conditions.

The same condition model is used at two levels:

- dialogue conditions decide which conversation may start for a player;
- choice conditions decide which answers are visible inside the selected conversation.

`PlayerProgressConditionSource` (behind the `DialogueConditionSource` port) reads quest statuses from `QuestStatusQuery`, skills from
`SkillSnapshotQuery`, and cached encounter outcomes from `EncounterStatusQuery`
into a `ConditionContext` for each evaluation. Skills are captured as immutable
`SkillSnapshot` records so later level changes do not alter an ongoing evaluation. This keeps player-owned progress out of shared dialogue definitions.

## Why `Condition` is an interface

The sealed `Condition` interface defines `isMet(ConditionContext)`. `QuestCondition` checks a set of accepted `QuestStatus` values (YAML `status` or `statuses`); an absent status is treated as `LOCKED`. `SkillCondition` finds the matching skill and requires at least the configured level.
`EncounterCondition` matches an explicit `EncounterStatus` for its `EncounterId`;
an absent cache entry satisfies no status, including `INCOMPLETE`. Unlike the quest
condition, it has no fallback because missing data can indicate an unloaded player
or a definition without cached progress. Both a dialogue and a choice use `allMatch`, so multiple requirements have AND semantics; an empty condition list means unconditional availability.

This behavior-oriented boundary keeps the selection service independent of a growing switch over YAML condition types. To add a condition kind, a developer must extend the sealed permits list, provide the needed data in `ConditionContext`, add YAML config and validation, and map the validated input into the new implementation. The sealed interface makes the supported set explicit.

## Encounter outcome conditions

Both dialogue and choice config beans support `condition.encounters`:

```yaml
condition:
  encounters:
    - id: farmer_rescue
      status: COMPLETED
```

The mapper produces `EncounterCondition(EncounterId.of("farmer_rescue"), EncounterStatus.COMPLETED)`.
Accepted outcomes are `INCOMPLETE`, `FAILED` and `COMPLETED`. Quest, skill and encounter
entries in the same block are combined with AND semantics. The status service
supplies an immutable cached map; selection does not load the database, create
entries or change outcomes. Each evaluation obtains a fresh snapshot, including
when a choice is rechecked before applying it.

The runtime `EncounterSessionService` manages active attack sessions and is deliberately
not used to read persistent outcomes. An outcome does not indicate whether a
session is currently running. Started sessions publish terminal results through the encounter lifecycle,
which updates cached outcomes before leave/shutdown persistence. Validated YAML
IDs are registered after database migration and before player listeners start.
Dialogue evaluation only reads these cached outcomes; it does not repair missing
data or write to the database. See the encounter
[outcome lifecycle](../encounters/outcome-lifecycle.md) for ordering guarantees.

## Choosing a dialogue

`DialogueSelector.select` filters an NPC's candidates by their top-level conditions and selects the eligible dialogue with the highest integer priority. An omitted priority is `0`. An unconditional dialogue can act as a fallback; a later story dialogue can have a higher priority once its prerequisites are met.

If no dialogue is eligible, `DialogueConversationUseCase.start` returns `false` and `NpcListener` opens the NPC quest menu. Equal priorities are not rejected during validation, so configurations whose conditions overlap should use distinct priorities instead of relying on tie behavior.

`availableChoices` filters a node's choices in their configured order. The session stores a visible node built from those choices. On a selection, it evaluates the original node again and refuses to apply a choice that has since become unavailable. A node transition also rebuilds the visible choices for the destination node. The top-level dialogue is selected once per conversation, not again after each node.

## Selection for other features

`DialogueSelectionQuery` lets the quest feature capture one `ConditionContext` and ask
`hasSelectedDialogue(context, npcId)`. `NpcQuestOfferQueryService` uses the same snapshot
for dialogue selection and for its own requirement evaluation, so both agree on one
player state.

`DialogueQuestMenuQuery.isReachable(context, npcId)` reads explicit `OPEN_QUESTS`
routes from that selected conversation without taking another player snapshot.
The quest feature uses this route alongside the no-dialogue fallback to determine
whether its NPC menu is accessible. Opening the menu still uses the existing
dialogue action at runtime; the query does not open it or bypass quest requirements.

## Quest lifecycle and menus

`ACCEPT_QUEST` delegates to `QuestInteractionUseCase.acceptFromDialogue`. For a `LOCKED` quest whose required quests and skills are met, that service unlocks and activates it, otherwise it returns `REQUIREMENTS_NOT_MET`; an `UNLOCKED` quest is activated. Active, ready and completed quests return an `AcceptanceResult` without repeating the transition. The session closes and releases the player before invoking the action. It currently does not display the result of the acceptance call.

`OPEN_QUESTS` delegates to `NpcQuestMenuPort` (implemented by `NpcQuestMenuAdapter` over the NPC menu controller) after closing the session. This keeps item delivery and other NPC quest-menu actions in the existing quest and delivery subsystems rather than duplicating them in dialogue code.

Quest definitions without `start` map to `Availability.DEFAULT`. `start.type: DIALOGUE` removes a locked dialogue quest from the ordinary global unlock path. The quest GUI and NPC quest GUI hide dialogue quests until their status is `ACTIVE`, `READY`, or `COMPLETED`; `PlayerQuestScopeQuery` provides that started-quest set. This lets a conversation introduce a quest while the existing menus continue to show its progress and delivery actions afterward.

Dialogue conditions and quest requirements are distinct. A dialogue condition controls presentation, and `ACCEPT_QUEST` delegates status transitions to the quest lifecycle. `DialogueMapper` adds the required quests and skills of a quest to the conditions of every choice that accepts it, so conversations, quest offers and menu routes hide the choice until the player meets them. `QuestLifecycleService` checks them again on acceptance. The NPC of a `start.type: NPC` quest is not checked, because the conversation itself replaces that talk. Authors only add conditions that belong to the story.


## Read-only quest offers

`dialogue.application.port.inbound.DialogueQuestOfferQuery.findReachableOffers`
returns immutable `(npcId, questId)` offers without opening a dialogue session or
performing an action. The `DialogueDefinitionSource` contract lives in
`dialogue.application.port.outbound`; its in-memory implementation stays in infrastructure.

The query captures one `ConditionContext`, selects the same highest-priority eligible
conversation as an actual interaction, and filters every visited choice using the same
`DialogueSelector` rules. It starts at the selected start node and follows only available
`next` links without an action. Terminal `ACCEPT_QUEST` choices produce offers; other
actions and action-bearing transitions are not crossed. This conservative traversal
does not predict effects of accepting a quest or starting an encounter.

A visited-node set bounds cycles and an insertion-ordered set deduplicates each NPC/quest
pair. Configured choice order and breadth-first traversal give deterministic results.
The same definition used by two NPCs retains both actual NPC identities across calls.
This is a synchronous cache-only query that may run from any thread. Callers must ensure
player data is ready before interpreting it as campaign guidance; the actual interaction
always rechecks current conditions. No database access, state changes or events occur.

`DialogueReachability` owns the shared traversal for both the quest-offer and
quest-menu queries. It returns visible terminal choices, preserving breadth-first
order and bounding cycles. A choice with both `next` and an action is excluded:
it is not a terminal action and does not form an action-free navigation edge.
