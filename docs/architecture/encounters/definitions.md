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
  area: farm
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
including on the first wave. Wave and enemy-group order are retained.

`spawn.area` names an area of [`areas.yml`](../definition-loading.md#areas), which provides
world and center; `spawn.radius` defaults to the radius of the area. The spawn area is a
horizontal disk in a named world; its Y coordinate is determined from terrain at runtime.
It is independent of the requesting NPC's position.

`timeout-seconds` is required and validated. A single runtime timeout begins once
the first wave has completely spawned, covers the whole attempt, and aborts it
with `FAILED` if it expires. It does not start during the initial wave delay.

## Raw beans and parser

The input model comprises `EncounterConfig`, `SpawnConfig`,
`WaveConfig` and `EnemyConfig`. Boxed numeric fields retain missing values as
`null`. Enemy targets remain raw strings until semantic validation succeeds.

`EncounterParserYamlImpl` applies the [shared parsing rules](../definition-loading.md). The caller owns and
closes the input stream. An empty document defines no encounter and is left out by the loader.

## Semantic validation

`EncounterValidator` evaluates every loaded definition against the injected
`EncounterValidationRule` implementations. Rules collect errors rather than
stopping at the first invalid field. The validation context carries both the
current raw definition and the complete catalogue.

| Rule | Checks |
| --- | --- |
| `EncounterFieldsRule` | Nonblank, unique ID and a positive `timeout-seconds` integer |
| `EncounterSpawnRule` | Spawn object, a known area and, if given, a positive finite radius |
| `EncounterWavesRule` | Nonempty waves and enemy lists, nonnull entries, nonnegative delays, supported entity targets and positive counts |

Targets are canonical namespaced enemy keys. The application-owned
`GameplaySourceCatalog` checks that the configured key identifies a supported living
enemy on the active platform. Invalid syntax, unknown keys, players and nonliving
entities produce field-specific validation errors without domain platform types.

Each [problem](../definition-loading.md#validation) names the file, the encounter, the YAML field path and the reason.
Paths use one-based wave and enemy positions, such as
`waves[2].enemies[1].amount`. Definitions with missing IDs use `<unknown>` in errors.

## Mapping and catalogue publication

`EncounterRegistry` performs the following startup steps:

1. load the discovered raw definitions;
2. validate the complete loaded catalogue;
3. fail with one `InvalidDefinitionException` that lists every problem;
4. map accepted definitions with `EncounterMapper`;
5. publish an unmodifiable map indexed by `EncounterId`.

The mapper converts the encounter ID to `EncounterId` and target strings to `EnemyKey`, resolves the area,
maps missing delays to zero
and turns nested beans to immutable domain records. The domain constructors additionally
enforce their own invariants and defensively copy collections. Mapping is not an
alternative to contextual validation.

The registry is constructed once. Editing YAML files does not mutate the active
catalogue or existing sessions; applying changes requires rebuilding the startup
catalogue, normally by restarting the plugin/server.

## Failure policy

| Failure | Current behavior |
| --- | --- |
| YAML syntax or binding failure | Loader logs the file and skips it |
| Files of the former format (`spawn.world`, `spawn.center`) | Loading fails and lists all of them |
| Empty YAML document | Loader leaves the file out |
| Missing or empty folder | Empty catalogue and one INFO line |
| Semantic validation failure | Registry construction fails with aggregated errors |
| File I/O failure | Registry construction fails with an `EncounterException` wrapping the I/O error |
| Dialogue reference to an absent encounter | Dialogue validation fails against the published encounter IDs |

The loader's skip policy matches the existing dialogue loading approach. A
malformed file that no dialogue references can therefore produce an incomplete
catalogue without stopping startup; parse logs remain relevant. The registry's
all-or-nothing semantic validation applies to the configurations that were loaded.
Files of the former format are the exception: they stop startup, as described in the
[shared failure policy](../definition-loading.md#failure-policy).

Loaded-world existence, world bounds of sampled positions and availability of a
spawnable Bukkit entity type are runtime adapter checks. A semantically valid
definition can still fail to spawn on the actual server.
