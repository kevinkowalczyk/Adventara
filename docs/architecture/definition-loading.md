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
| `YamlDefinitionDirectory`  | Read a folder with one definition per file, in the order of the given names |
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
| Empty quest or campaign file                                | Treated like a file that cannot be parsed                |
| Empty dialogue or encounter file                            | The validator reports it, so startup fails               |

A skipped file is missing for everyone who refers to it. If a campaign lists a quest whose file was
skipped, campaign validation fails as well; the parse error above it in the log is the cause.

## Exceptions

`abilities.yml` keeps its own loader because it reports the YAML line of every error. `xpcurve.yml` has a
small loader without a config bean. `messages.yml` and `config.yml` use Bukkit's configuration API.

## Adding a definition type

1. Write config beans with a no-argument constructor and setters, with strings for IDs and enum names.
2. Create the parser with `new YamlDefinitionParser<>(MyConfig.class, "my definition")`; use
   `YamlDefinitionDirectory` for a folder.
3. Validate the complete raw catalogue and collect all errors, then map it.
