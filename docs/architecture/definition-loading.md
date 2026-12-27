# Definition loading

Quests, dialogues, encounters, campaigns, achievements, NPCs and reward items are configured in YAML.
Areas, which quests and encounters refer to, are configured there too.
All of them take the same path:

```text
YAML file ─► parser ─► *Config bean ─► validator ─► mapper ─► immutable domain definition
             shared    raw values      feature      feature
```

A feature owns its config beans, validation rules and mapper. How a YAML document is read and how problems are
reported is shared code in `shared.infrastructure.definition`:

| Type                       | Task                                                                      |
|----------------------------|---------------------------------------------------------------------------|
| `YamlDefinitionParser`     | Bind one document to a config bean and apply the rules below              |
| `YamlDefinitionDirectory`  | Read an optional folder with one definition per file, in the order of the given names |
| `YamlDefinitionFile`       | Read an optional file that holds all definitions of one kind              |
| `FileDefinitionConfig`     | Base of config beans with a file of their own; validation errors name that file |
| `DefinitionParseException` | The document is malformed or does not fit the config bean                 |
| `FormerFormatException`    | Such a document is written in a former format; it stops the start         |
| `DefinitionValidator<C>`   | Interface of every check on raw definitions                               |
| `ConfigProblems`           | Collects the problems of all files, with helpers for common checks        |
| `DefinitionDependencies`   | Find definitions that can never unlock because of a cycle                 |
| `InvalidDefinitionException` | Definitions could be read but are wrong; lists every problem            |

## Rules for every definition file

- Property names may be written in kebab case (`final-quest`) or camel case (`finalQuest`). Map keys are
  data and keep their spelling.
- Duplicate keys and unknown properties are errors.
- A configuration object must be a mapping; `completion: []` is an error, not an empty object.
- An integer property needs an unquoted integer within the `int` range. `"5"`, `1.5` and `3000000000` are errors.

Config beans keep IDs, enum names and references as strings. A wrong value therefore reaches the validator,
which reports it with the definition and the field path.

## Validation

A check implements `DefinitionValidator<C>` and adds what it finds to the given `ConfigProblems`. `C` is what the
check needs to see:

- **One file holds all definitions** (`npcs.yml`, `rewards.yml`, `areas.yml`, `achievements.yml`): `C` is the config bean of the file.
- **One file per definition, split into rules** (quests, dialogues, encounters): `C` is a context record with the
  definition, the whole catalogue and the IDs it may refer to. `QuestValidationRule`, `DialogueValidationRule` and
  `EncounterValidationRule` fix that type, and the validator of the feature runs every rule that is a Spring bean.
- `CampaignValidator` checks the whole catalogue without separate rules and only shares the collector.

All files of a feature report into one collector, and the registry calls `throwIfAny` once at the end. An
operator therefore sees every problem of a feature in one start. `ConfigProblems.in(file, id)` returns a view whose
lines name the definition:

```text
Quest validation failed:
 - quests/stones.yml (stones_for_the_wall): 'start.npc' does not exist: captain
 - quests/bread.yml (fresh_bread): 'rewards.items.bread' must be positive, was 0
```

- The quoted path is the one in the file; list positions count from 1.
- A line that two rules find is reported once. `each` and `eachEntry` report an entry without content, so a rule never gets null.
- Prefer the helpers (`notBlank`, `constant`, `required`, `optional`, `each`, `eachRequired`, `eachEntry`) over own messages, so the
  same mistake reads the same in every file.

## Failure policy

| Failure                                                     | Behavior                                                 |
|-------------------------------------------------------------|----------------------------------------------------------|
| One file of a folder cannot be parsed                       | The file is logged and skipped                           |
| Files of a folder use a former format                       | Startup fails; the error lists all of them               |
| `achievements.yml`, `npcs.yml`, `rewards.yml`, `areas.yml` cannot be parsed | Startup fails                           |
| A file cannot be read                                       | Startup fails                                            |
| Validation finds errors                                     | Startup fails; the error lists all of them               |
| A source is missing or has no definitions                   | Empty catalogue and one INFO line                        |
| One of several files in a folder is empty                   | The file is left out; one INFO line names all of them    |

A skipped file is missing for everyone who refers to it. If a campaign lists a quest whose file was
skipped, campaign validation fails as well; the parse error above it in the log is the cause.

A file of a former format is not skipped. Its definition would vanish, and `orphaned-quest-data.mode:
DELETE_MISSING` would delete the progress for it. The quest and encounter parsers recognise such a file and throw
`FormerFormatException`; `YamlDefinitionDirectory` reads the rest of the folder and then fails with every such file.

## Optional sources

`npcs.yml`, `rewards.yml`, `areas.yml`, `achievements.yml`, `campaigns/`, `dialogues/` and `encounters/` are optional,
independent of `default-content.enabled`. The loaders return an empty catalogue and the shared classes log
`No NPC definitions found (npcs.yml missing or empty)`. "Empty" covers an empty document, one with only
comments and a root key without entries (`npcs:`). A file that exists but cannot be read is still an error.

An empty catalogue never relaxes a reference. Validators look IDs up in the loaded catalogues and do not know
whether a file existed, so a dangling reference fails either way. The message names the file and the ID:

| Reference                                 | Checked by                                               |
|-------------------------------------------|----------------------------------------------------------|
| Quest → NPC (start)                       | `StartRule`                                              |
| Quest → quest                             | `RequiresRule`                                           |
| Quest → area                              | `AreaReferenceRule`                                      |
| Encounter → area                          | `EncounterSpawnRule`                                     |
| Quest → NPC (delivery)                    | `DeliveryNpcRule`                                        |
| Quest → reward                            | `RewardsRule`                                            |
| Campaign → quest                          | `CampaignValidator`                                      |
| Dialogue → quest, encounter               | `DialogueNodesRule`, `DialogueConditionsRule`, `DialogueEncountersRule` |
| NPC → dialogue                            | `InMemoryDialogueDefinitionSource`                       |
| Achievement → quest, campaign             | `AchievementConfigValidator`                             |

Quests have no field for dialogues or encounters, and a dialogue does not name its NPC; the NPC lists its dialogues.

`DefaultDefinitionConfig` is the only place that installs bundled files, and only while the default content is
enabled. It then also replaces a blank `npcs.yml`, `rewards.yml` or `areas.yml`, because the bundled quests refer to them.
A file with any text is never replaced. A blank `achievements.yml` stays, since nothing refers to it.

When the default content is disabled later, the installed `npcs.yml` and `achievements.yml` would still refer to
bundled dialogues, quests and campaigns that are no longer loaded. `ignoresBundledFile` therefore skips either
file while it is byte-identical to the one in the plugin jar. An edited copy, or one from an older version whose
bundled file has changed since, is loaded and validated as usual. `rewards.yml` and `areas.yml` refer to nothing and are always loaded.

In game, commands and menus stay available and show an empty state. Without NPCs `NpcSpawner` ignores chunks, and
without achievements `AchievementProgressService` drops progress instead of counting it. Campaign and encounter
listeners find nothing in their catalogue or session map and schedule nothing.

## Areas

`shared.infrastructure.definition.area` is shared because quests and encounters refer to areas. `AreaParser`
and `AreaLoaderYamlImpl` read `areas.yml`, `AreaValidator` requires a world, a finite center and a positive
radius, and `AreaCatalog` keeps the validated `Area` records in memory. `AppConfig` installs the bundled file
and provides its location as `AreaFile`.

## Exceptions

`abilities.yml` keeps its own loader because it reports the YAML line of every error. `xpcurve.yml` has a
small loader without a config bean. `messages.yml` and `config.yml` use Bukkit's configuration API.

## Adding a definition type

1. Write config beans with a no-argument constructor and setters, with strings for IDs and enum names.
2. Create the parser with `new YamlDefinitionParser<>(MyConfig.class, "my definition")`; use
   `YamlDefinitionDirectory` for a folder.
3. Implement `DefinitionValidator`, collect the problems of the complete raw catalogue in one `ConfigProblems`
   and call `throwIfAny` before mapping. If each definition has its own file, let the config bean extend
   `FileDefinitionConfig` and pass `sourceFile()` to `ConfigProblems.in`.
