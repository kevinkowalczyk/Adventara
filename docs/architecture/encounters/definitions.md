# Definitions, Parsing, and Validation

> Part of the [Encounter System documentation](index.md).

## File discovery

`AppConfig.encounterResourceNames` discovers encounter definitions in the plugin
data folder's `encounters/` directory. It creates the directory, scans immediate
files with `.yml` or `.yaml` extensions and sorts their names. It does not recurse
into subdirectories.

`DefaultDefinitionConfig.saveDefaultEncounters` installs missing bundled files
when `default-content.enabled` is true. Existing files are preserved. When default
content is disabled, the discovery result excludes bundled encounter file names,
including previously installed copies.

Spring supplies the discovered names through `@Qualifier("encounterResourceNames")`.
`EncounterLoaderYamlImpl` receives the plugin data directory through
`@Qualifier("dataFolderPath")` and resolves each name underneath `encounters/`.
The definition's `id`, rather than its file name, is the runtime lookup key.

## Configuration shape

```yaml
id: farmer_rescue
spawn:
  world: world
  center:
    x: 122
    z: -340
  radius: 20
waves:
- enemies:
  - target: minecraft:zombie
    amount: 8
- delay-seconds: 5
  enemies:
  - target: minecraft:skeleton
    amount: 4
timeout-seconds: 180
```

Each wave has its own delay **before** spawning. An omitted delay maps to zero,
including on the first wave. Wave and enemy-group order are retained. The spawn
area is a horizontal disk in a named world; its Y coordinate is determined from
terrain at runtime. It is independent of the requesting NPC's position.

`timeout-seconds` is required and validated. A single runtime timeout begins once
the first wave has completely spawned, covers the whole attempt, and aborts it
with `FAILED` if it expires. It does not start during the initial wave delay.

## Raw beans and parser

The input model comprises `EncounterConfig`, `SpawnConfig`, `CenterConfig`,
`WaveConfig` and `EnemyConfig`. Boxed numeric fields retain missing values as
`null`. Enemy targets remain raw strings until semantic validation succeeds.

`EncounterParserYamlImpl` owns a final SnakeYAML instance. Its synchronized
`parse` method serializes access because SnakeYAML maintains mutable parsing
state. The caller owns and closes the input stream.

Parser construction supplies:

- property conversion from kebab-case YAML names to camel-case bean fields;
- explicit element types for the `waves` and `enemies` collections;
- rejection of duplicate YAML mapping keys;
- mapping-shape checks for configuration objects;
- integer-tag checks and exact range checks for integer bean fields.

Consequently, fractional numbers and numeric strings are not silently narrowed
into integer counts or delays. Unknown properties, incompatible shapes and other
binding failures become `EncounterParseException`. An empty document is retained
as a null configuration so the validator can report it.

## Semantic validation

`EncounterValidatorImpl` evaluates every loaded definition against the injected
`EncounterValidationRule` implementations. Rules collect errors rather than
stopping at the first invalid field. The validation context carries both the
current raw definition and the complete catalogue.

| Rule | Checks |
| --- | --- |
| `EncounterFieldsRule` | Nonblank, unique ID and a positive `timeout-seconds` integer |
| `EncounterSpawnRule` | Spawn object, nonblank world, complete center, finite X/Z and positive finite radius |
| `EncounterWavesRule` | Nonempty waves and enemy lists, nonnull entries, nonnegative delays, supported entity targets and positive counts |

Targets are canonical namespaced enemy keys. The application-owned
`GameplaySourceCatalog` checks that the configured key identifies a supported living
enemy on the active platform. Invalid syntax, unknown keys, players and nonliving
entities produce field-specific validation errors without domain platform types.

`EncounterValidationResult` identifies the encounter, YAML field path and reason.
Paths use one-based wave and enemy positions, such as
`waves[2].enemies[1].amount`. Definitions with missing IDs use `<unknown>` in errors.

## Mapping and catalogue publication

`EncounterRegistry` performs the following startup steps:

1. load the discovered raw definitions;
2. validate the complete loaded catalogue;
3. aggregate semantic failures into one `EncounterException`;
4. map accepted definitions with `EncounterMapper`;
5. publish an unmodifiable map indexed by `EncounterId`.

The mapper converts the encounter ID to `EncounterId` and target strings to `EnemyKey`, missing delays to zero,
and nested beans to immutable domain records. The domain constructors additionally
enforce their own invariants and defensively copy collections. Mapping is not an
alternative to contextual validation.

The registry is constructed once. Editing YAML files does not mutate the active
catalogue or existing sessions; applying changes requires rebuilding the startup
catalogue, normally by restarting the plugin/server.

## Failure policy

| Failure | Current behavior |
| --- | --- |
| YAML syntax or binding failure | Loader logs the file and skips it |
| Empty YAML document | Validator reports a null definition |
| Semantic validation failure | Registry construction fails with aggregated errors |
| File I/O failure | Registry construction fails with an `EncounterException` wrapping the I/O error |
| Dialogue reference to an absent encounter | Dialogue validation fails against the published encounter IDs |

The loader's skip policy matches the existing dialogue loading approach. A
malformed file that no dialogue references can therefore produce an incomplete
catalogue without stopping startup; parse logs remain relevant. The registry's
all-or-nothing semantic validation applies to the configurations that were loaded.

Loaded-world existence, world bounds of sampled positions and availability of a
spawnable Bukkit entity type are runtime adapter checks. A semantically valid
definition can still fail to spawn on the actual server.
