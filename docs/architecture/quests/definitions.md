# Quest Definition Loading and Mapping

Quest YAML is treated as external configuration. SnakeYAML first binds it to
input-only `*Config` classes. Validation runs against these raw values; only a
valid, cycle-free catalogue is mapped into the runtime quest model.

```text
YAML files
   │ SnakeYAML
   ▼
QuestConfig / StartConfig / RequiresConfig / ObjectiveConfig / RewardsConfig
   │ field and reference validation
   │ dependency-cycle validation
   ▼
QuestMapper ── availability, category and requirements
   └── ObjectiveFactory ──► BlockObjective / BlockTagObjective / EntityKillObjective /
                            EncounterObjective / StructureObjective / VisitLocationObjective /
                            TalkToNpcObjective / DeliveryObjective / CraftItemObjective
   ▼
Quest domain objects
```

## Input configuration models

`YamlQuestParserImpl` uses SnakeYAML to create `QuestConfig` with its `StartConfig`,
`RequiresConfig`, `RewardsConfig` and a map of `ObjectiveConfig`, keyed by the objective key.
These are mutable beans because SnakeYAML populates their fields. They represent the
external YAML shape, including optional and potentially invalid combinations. A rejected
file with keys of the former format (`questType`, `method`, `requirements`) is reported as
such, with a pointer to the migration section of the user guide, and
[stops the start](../definition-loading.md#failure-policy).

The getters of `target`, `tag` and `item` add an omitted `minecraft:` namespace through
`NamespacedKeys`, so validation and mapping see the same value.

The parser applies the [shared parsing rules](../definition-loading.md) and is responsible for syntax
and binding errors. It does not decide
whether a referenced NPC or quest exists, nor does it instantiate runtime
behavior types.

## Validation before mapping

`QuestRegistryImpl` loads the complete catalogue and passes the configs to
`QuestValidator`, which [collects all problems](../definition-loading.md#validation). Rules check required fields, valid type-specific fields,
positive amounts, known NPC, quest, reward and area IDs, a category that can be derived,
and other cross-definition constraints. Duplicate objective keys are duplicate map keys and
already rejected by the parser. The validator also names every quest that can
never unlock because the required quests form a cycle.

Validation works on the raw config strings. Only after it passes does the
mapper convert identifiers into `QuestId`, `NpcId` and `ObjectiveKey`, so a
blank or whitespace-only id or objective key is reported as a configuration
error instead of failing in a value object's constructor.

Only after validation passes does the registry invoke `QuestMapper`.
This prevents malformed configuration from leaking into services that expect a
valid domain quest.

## Factories and runtime types

`ObjectiveFactory` maps explicit `BLOCK_BREAK`, `ENTITY_KILL`,
`COMPLETE_ENCOUNTER`, `DISCOVER_STRUCTURE`, `VISIT_LOCATION`, `TALK_TO_NPC`, `DELIVERY` and
`CRAFT_ITEM` actions to their typed records. A block action requires exactly one of raw `target`
or `tag`; other action types reject tags. `EncounterObjectiveRule` validates `encounter`
references through `EncounterCatalogQuery`, and `ObjectivesRule` restricts `COMPLETE_ENCOUNTER`,
`VISIT_LOCATION` and `TALK_TO_NPC` to `amount: 1`. There is no default action or legacy progress
model. `ObjectiveSourceRule` checks canonical keys and registered block tags through the
application-owned `GameplaySourceCatalog`, and checks crafted item keys against
`RewardItemTypeCatalog`; discovery validates the supported `StructureType`. Only validated values
become `BlockKey`, `EnemyKey`, `BlockTagKey` or `ItemKey` objects. `ObjectiveFactory` resolves an
`area` id through the shared `AreaCatalog` into a `QuestArea`. `VISIT_LOCATION` requires `area`
and uses `LocationVisitService` to keep an in-memory index of players with open visit objectives,
so movement of other players costs one map lookup. For the rest, only positions inside an area of
their open visit quests reach the progress recorder. `QuestLocationProgressListener` forwards
block-changing movement, teleports, world changes and respawns, while
`LocationVisitEventListener` handles login, logout, quest activation, status transitions and
progress updates using `PlayerPositionSource`. `TALK_TO_NPC` requires a configured `npc`
(validated by `DeliveryNpcRule`). `NpcListener` reports the talk to `QuestProgressRecorder` within the
click itself: right after `DialogueConversationUseCase.start` returned `STARTED`, or before it opens
the fallback quest menu. A quest offered in that interaction can only be accepted by later input, so
it is not active yet and is never credited. A `BLOCKED` start counts nothing.

`QuestMapper` translates the rest of the file into the domain model:

| YAML | Domain |
| --- | --- |
| no `start` or `start.type: JOURNAL` | `Availability.DEFAULT` |
| `start.type: NPC` | `Availability.DEFAULT` and `TalkToNpcRequirement` |
| `start.type: DIALOGUE` | `Availability.DIALOGUE` |
| `category`, or derived from the objective types | `questType` |
| `requires`, `start.npc` | requirements in the order quests, NPC, skills |
| `rewards` | items, then money, then skill experience |

Objectives and requirements expose behavior-oriented interfaces, while
type-specific data lives in their concrete records. Runtime consumers can use
`instanceof` or exhaustive switches instead of nullable accessors such as
`getNpc()` on every objective type.

## Why keep the boundary

The config and domain types have different jobs. Config types mirror the YAML
schema and tolerate incomplete input long enough to report useful validation
errors. Domain types represent already validated concepts with type-specific
behavior.

This separation keeps SnakeYAML and validation concerns out of the runtime
model. It also makes parser and validator tests independent from Bukkit. The
trade-off is an explicit mapping step: adding a YAML field or a new objective
or requirement type may require coordinated changes to config, validation,
mapping, and runtime consumers.

Quest IDs and objective keys are durable identifiers used by progress storage.
Changing a display name is presentation-only; changing those keys can orphan
existing player progress and should be treated as a data migration.
