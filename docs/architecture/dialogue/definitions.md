# Definitions, Validation, and Repository

> Part of the [NPC Dialogue System documentation](index.md).

## YAML and NPC references

Each file in the plugin data folder's `dialogues/` directory defines one dialogue. An NPC lists candidate dialogue IDs in `npcs.yml`; the dialogue file itself does not contain an NPC ID.

```yaml
# excerpt from npcs.yml
npcs:
  - id: miner
    dialogues:
      - miner_intro
      - miner_spare_tools
```

```yaml
# dialogues/miner_spare_tools.yml
id: miner_spare_tools
start: greeting
priority: 10
condition:
  quests:
    - id: miners_materials
      status: COMPLETED
nodes:
  greeting:
    text: "The forge needs more supplies."
    choices:
      - text: "I will help."
        action: ACCEPT_QUEST
        quest: the_miners_spare_tools
```

`nodes` is a map keyed by author-chosen node names. A choice has exactly one outcome: `next` points to another node, or `action` ends the dialogue with `CLOSE`, `OPEN_QUESTS`, `ACCEPT_QUEST` or `START_ENCOUNTER`. Quest acceptance needs
a quest ID; encounter start needs an encounter ID. Optional `condition` blocks can appear on the whole dialogue and on individual choices.

## Discovery and parsing

`AppConfig.dialogueResourceNames` creates the data directory, optionally installs missing bundled definitions through `DefaultDefinitionConfig`, and discovers `.yml` and `.yaml` files in sorted order. With bundled content disabled, the scan excludes bundled file names. Existing files are never overwritten by the default installer.

`DialogueLoaderYamlImpl` reads those files and delegates to `DialogueParserYamlImpl`. The parser binds YAML to mutable `DialogueConfig` beans with the [shared parsing rules](../definition-loading.md); `nodes` can therefore have arbitrary keys while their values still bind to `DialogueNodeConfig`. Duplicate YAML keys are rejected.

The config beans retain `action`, quest and encounter `status`, and skill `type` as strings. An unknown value can pass parsing and receive a precise validation error at its dialogue or choice location. Binding these fields directly to enums would fail earlier with a less contextual parse exception. The runtime model still uses enums after validation.

A missing folder and empty files mean no dialogues; see [optional sources](../definition-loading.md#optional-sources).

Syntax or binding failures become `DefinitionParseException`. The loader logs and skips such a file; file I/O errors propagate to the registry. A skipped dialogue referenced by an NPC will later fail repository construction as an unknown dialogue ID. An unreferenced malformed file can leave the server with an incomplete catalogue, so parse logs matter.

## Validation before mapping

`DialogueRegistry` obtains known quest IDs from `QuestCatalogQuery` and encounter IDs
from `EncounterCatalogQuery` (as raw strings for the validator), then validates all loaded configs before invoking `DialogueMapper`. `DialogueValidator` runs four rules:

| Rule                     | Checks                                                                                                                                               |
|--------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------|
| `DialogueIdentityRule`   | Nonblank and unique dialogue ID, start node, and nonempty node map.                                                                                  |
| `DialogueNodesRule`      | Node and choice text, valid `next` targets, exactly one choice outcome, known action and quest references.                                           |
| `DialogueConditionsRule` | Nonempty condition blocks, known quest and encounter IDs, valid status and skill names, exactly one of a quest's `status` and a nonempty `statuses` list, positive levels, and no duplicate quest, skill or encounter entries within one block. |
| `DialogueEncountersRule` | Known encounter action references and association with `START_ENCOUNTER`. |

Validation covers both dialogue-level and choice-level conditions. All problems are [collected](../definition-loading.md#validation), and the registry throws one `InvalidDefinitionException` instead of publishing partially mapped definitions. It does not validate whether two eligible dialogues for the same NPC share a priority.

## Mapping and indexes

`DialogueMapper` implements `Function<DialogueConfig, Dialogue>`. It converts action strings to `DialogueAction`, status strings to `QuestStatus` or `EncounterStatus`, and skill strings to `SkillType`. Encounter IDs of `START_ENCOUNTER` choices and of encounter conditions become `EncounterId` values after validation. It also turns condition entries into `QuestCondition`, `SkillCondition` and `EncounterCondition` objects. The runtime records copy node, choice, and condition collections so a conversation does not depend on mutable SnakeYAML beans.

`InMemoryDialogueDefinitionSource` (the adapter of `DialogueDefinitionSource`) builds two startup indexes: `DialogueId` to `Dialogue`, and `NpcId` to the NPC's candidate dialogue list. It rejects duplicate dialogue IDs and reports all blank or unknown dialogue references of the NPCs together.

`Dialogue.id` is a `DialogueId`; `DialogueMapper` converts the raw id after validation. `NpcDefinition.dialogueIds` keeps the raw strings from `npcs.yml`, because `dialogue.domain` already depends on `npc.domain` (`DialogueSession` holds an `NpcId`) and the domain-cycle rule forbids the reverse direction. The dialogue source converts each reference with `DialogueId.of` when it builds the NPC index. These indexes avoid reparsing YAML on an NPC click. File changes require restarting or rebuilding this catalogue.

The source copies its outer maps, but currently stores mutable lists as NPC index values and returns those lists directly. Callers should treat them as read-only; a future defensive copy would make that contract enforceable.
