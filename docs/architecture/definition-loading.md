# Definition loading

Quests, dialogues, encounters, campaigns, achievements, NPCs and reward items are configured in YAML.
All of them take the same path:

```text
YAML file ─► parser ─► *Config bean ─► validator ─► mapper ─► immutable domain definition
             shared    raw values      feature      feature
```

A feature owns its config beans, validator and mapper. How a YAML document is read is shared code in
`shared.infrastructure.definition`:

| Type                       | Task                                                                      |
|----------------------------|---------------------------------------------------------------------------|
| `YamlDefinitionParser`     | Bind one document to a config bean and apply the rules below              |
| `YamlDefinitionDirectory`  | Read an optional folder with one definition per file, in the order of the given names |
| `YamlDefinitionFile`       | Read an optional file that holds all definitions of one kind              |
| `FileDefinitionConfig`     | Base of config beans with a file of their own; validation errors name that file |
| `DefinitionParseException` | The document is malformed or does not fit the config bean                 |

## Rules for every definition file

- Property names may be written in kebab case (`final-quest`) or camel case (`finalQuest`). Map keys are
  data and keep their spelling.
- Duplicate keys and unknown properties are errors.
- A configuration object must be a mapping; `completion: []` is an error, not an empty object.
- An integer property needs an unquoted integer within the `int` range. `"5"`, `1.5` and `3000000000` are errors.

Config beans keep IDs, enum names and references as strings. A wrong value therefore reaches the validator,
which reports it with the definition and the field path.

## Failure policy

| Failure                                                     | Behavior                                                 |
|-------------------------------------------------------------|----------------------------------------------------------|
| One file of a folder cannot be parsed                       | The file is logged and skipped                           |
| `achievements.yml`, `npcs.yml`, `rewards.yml` cannot be parsed | Startup fails                                         |
| A file cannot be read                                       | Startup fails                                            |
| Validation finds errors                                     | Startup fails; the error lists all of them               |
| A source is missing or has no definitions                   | Empty catalogue and one INFO line                        |
| One of several files in a folder is empty                   | The file is left out; one INFO line names all of them    |

A skipped file is missing for everyone who refers to it. If a campaign lists a quest whose file was
skipped, campaign validation fails as well; the parse error above it in the log is the cause.

## Optional sources

`npcs.yml`, `rewards.yml`, `achievements.yml`, `campaigns/`, `dialogues/` and `encounters/` are optional,
independent of `default-content.enabled`. The loaders return an empty catalogue and the shared classes log
`No NPC definitions found (npcs.yml missing or empty)`. "Empty" covers an empty document, one with only
comments and a root key without entries (`npcs:`). A file that exists but cannot be read is still an error.

An empty catalogue never relaxes a reference. Validators look IDs up in the loaded catalogues and do not know
whether a file existed, so a dangling reference fails either way. The message names the file and the ID:

| Reference                                 | Checked by                                               |
|-------------------------------------------|----------------------------------------------------------|
| Quest → NPC (requirement)                 | `RequirementValidationRule`                              |
| Quest → NPC (delivery)                    | `DeliveryNpcRule`                                        |
| Quest → reward                            | `RewardsRule`                                            |
| Campaign → quest                          | `CampaignValidator`                                      |
| Dialogue → quest, encounter               | `DialogueNodesRule`, `DialogueConditionsRule`, `DialogueEncountersRule` |
| NPC → dialogue                            | `InMemoryDialogueDefinitionSource`                       |
| Achievement → quest, campaign             | `AchievementConfigValidator`                             |

Quests have no field for dialogues or encounters, and a dialogue does not name its NPC; the NPC lists its dialogues.

`DefaultDefinitionConfig` is the only place that installs bundled files, and only while the default content is
enabled. It then also replaces a blank `npcs.yml` or `rewards.yml`, because the bundled quests refer to them.
A file with any text is never replaced. A blank `achievements.yml` stays, since nothing refers to it.

When the default content is disabled later, the installed `npcs.yml` and `achievements.yml` would still refer to
bundled dialogues, quests and campaigns that are no longer loaded. `ignoresBundledFile` therefore skips either
file while it is byte-identical to the one in the plugin jar. An edited copy, or one from an older version whose
bundled file has changed since, is loaded and validated as usual. `rewards.yml` refers to nothing and is always loaded.

In game, commands and menus stay available and show an empty state. Without NPCs `NpcSpawner` ignores chunks, and
without achievements `AchievementProgressService` drops progress instead of counting it. Campaign and encounter
listeners find nothing in their catalogue or session map and schedule nothing.

## Exceptions

`abilities.yml` keeps its own loader because it reports the YAML line of every error. `xpcurve.yml` has a
small loader without a config bean. `messages.yml` and `config.yml` use Bukkit's configuration API.

## Adding a definition type

1. Write config beans with a no-argument constructor and setters, with strings for IDs and enum names.
2. Create the parser with `new YamlDefinitionParser<>(MyConfig.class, "my definition")`; use
   `YamlDefinitionDirectory` for a folder.
3. Validate the complete raw catalogue and collect all errors, then map it. Let the config bean extend
   `FileDefinitionConfig` and add `sourceFile()` to the errors if each definition has its own file.
