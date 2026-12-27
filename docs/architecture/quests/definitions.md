# Quest Definition Loading and Mapping

Quest YAML is treated as external configuration. SnakeYAML first binds it to
input-only `*Config` classes. Validation runs against these raw values; only a
valid, cycle-free catalogue is mapped into the runtime quest model.

```text
YAML files
   │ SnakeYAML
   ▼
QuestConfig / ObjectiveConfig / RequirementConfig / RewardConfig
   │ field and reference validation
   │ dependency-cycle validation
   ▼
QuestMapper
   ├── ObjectiveFactory ──► BlockObjective / BlockTagObjective /
   │                       EntityKillObjective / StructureObjective / DeliveryObjective
   └── RequirementFactory ► CompletedQuestRequirement /
                             SkillLevelRequirement / TalkToNpcRequirement
   ▼
Quest domain objects
```

## Input configuration models

`YamlQuestParserImpl` uses SnakeYAML to create `QuestConfig`, which contains
`ObjectiveConfig`, `RequirementConfig`, and `RewardConfig` values. These are
mutable beans because SnakeYAML populates their fields. They represent the
external YAML shape, including optional and potentially invalid combinations.

The parser applies the [shared parsing rules](../definition-loading.md) and is responsible for syntax
and binding errors. It does not decide
whether a referenced NPC or quest exists, nor does it instantiate runtime
behavior types.

## Validation before mapping

`QuestRegistryImpl` loads the complete catalogue and passes the configs to
`QuestValidator`, which [collects all problems](../definition-loading.md#validation). Rules check required fields, valid type-specific fields,
positive amounts, known NPC and quest IDs, unique objective keys, and other
cross-definition constraints. The validator also names every quest that can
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
`DISCOVER_STRUCTURE` and `DELIVERY` actions to their typed records. A block action
requires exactly one of raw `target` or `tag`; other action types reject tags.
There is no default action or legacy progress model. `ObjectiveSourceRule` checks
canonical keys and registered block tags through the application-owned
`GameplaySourceCatalog`; discovery validates the supported `StructureType`.
Only validated values become `BlockKey`, `EnemyKey` or `BlockTagKey` objects.
`RequirementFactory` maps requirements to their sealed domain implementations.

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
factory mapping, and runtime consumers.

Quest IDs and objective keys are durable identifiers used by progress storage.
Changing a display name is presentation-only; changing those keys can orphan
existing player progress and should be treated as a data migration.
