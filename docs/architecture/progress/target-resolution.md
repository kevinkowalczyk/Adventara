# Source identities, tags and gameplay ports

Gameplay records platform-neutral `BlockKey`, `EnemyKey` and `BlockTagKey`
identities. Keys use canonical lowercase namespaces and paths. `BlockSource`
contains the original block key and a defensively copied set of block tags.
No domain object retains a Bukkit block, material, entity or registry object.

## Configuration contracts

The gameplay domain owns `GameplaySourceCatalog`. It checks whether configured
block keys, living enemy keys and block tags exist and lists them for discovery.
`BukkitGameplaySourceCatalog` consults the server's definitions. Item-only materials,
air, players and nonliving entities are not supported concrete quest sources.
Tests provide a small immutable catalog instead of loading Minecraft.

Objectives require an explicit action type:

- `BLOCK_BREAK`: either `BlockObjective` with an exact `BlockKey` or
  `BlockTagObjective` with a `BlockTagKey`;
- `ENTITY_KILL`: `EntityKillObjective` with `EnemyKey` and an optional area;
- `DISCOVER_STRUCTURE`: `StructureObjective` with the supported `StructureType`;
- `VISIT_LOCATION`: `VisitLocationObjective` with a required `QuestArea` and `amount` fixed to `1`;
- `TALK_TO_NPC`: `TalkToNpcObjective` with a configured `NpcId` and `amount` fixed to `1`;
- `DELIVERY`: the existing NPC/item delivery request;
- `CRAFT_ITEM`: `CraftItemObjective` with an `ItemKey` validated against `RewardItemTypeCatalog`.

The raw YAML target/tag strings are validated before mapping. There is no
`QuestTargetType`, `PROGRESS` default, semantic alias registry or quest
classification table. Structure types remain a domain enum because discovery
supports a defined set of behaviors, rather than every server structure key.

## Snapshot boundary

`BukkitBlockSourceFactory` indexes block tag memberships from server definitions
at plugin startup. Its immutable index allows ordinary and synthetic actions to
capture all tags without repeatedly scanning the registry. Capturing precedes
handlers that can change a block. Datapack changes require a restart to rebuild
this index; a server reload does not refresh it automatically.

`BukkitEnemyKeyFactory` captures an entity type key during the death event.
Killer attribution and `WorldPosition` retain their original meaning: position
is the enemy's death location, not the player's current position.

## Independent skill rewards

`BlockSkillRewardResolver` and `EnemySkillRewardResolver` remain application-owned
skill ports. Pure vanilla rules preserve existing base XP and tag fallbacks;
Bukkit bindings compose these implementations. The log/wool helpers on
`BlockSource` query captured tag keys, not the world.

```text
owning region/entity context
             |
original immutable source
             |
GameplayProgressService
       |                  |
source event        ActionExperiencePort
       |                  |
quest matching        one addExperience call
achievement counters  ExperienceGainEvent after assignment
```

Every eligible source action publishes one event, even without a skill reward.
Only the common gameplay service awards block/kill XP. These events carry no
XP request, and no skill subscriber awards XP from those events. The service
records supplied actions once per invocation; it does not globally deduplicate
arbitrary repeated publications. XP runtime failures are logged, preserving the
former subscriber isolation before synthetic `breakNaturally` operations.

## Matching and aggregate counters

The quest listener performs one snapshot update per event. Each incomplete exact
or tagged objective advances at most once. One oak log can advance both an
exact oak-log objective and a logs-tag objective, without doubling either.
Kill areas apply to the death snapshot. Structure discoveries directly match
`StructureObjective`; no exploration-to-quest alias mapper is necessary.

Achievements receive the same concrete identities. `recordBlockAction` batches
exact, all captured tags and the aggregate counter in one cache mutation.
The aggregate increments once regardless of the number of tags. Affected
achievement IDs are combined before evaluation, and loading buffers retain the
whole immutable block action. Persistence encodes concrete keys directly and
block tags with a `#` prefix.

## Preserved execution boundaries

Crop maturity, placement checks, event priorities and attribution remain at their
existing entry points. Tree Feller excludes its triggering block, and additional
blocks use the shared publisher. Super Breaker uses the same path. Publication
still precedes `breakNaturally`; eligibility and ability behavior are unchanged.

`CraftItemListener` listens exclusively to `CraftItemEvent` (not `PrepareItemCraftEvent`,
`CrafterCraftEvent` or inventory change events) and computes the taken output quantity once per click.
`GameplayProgressService.recordItemCraft` publishes `ItemCraftedEvent` without awarding skill XP;
`QuestProgressListener` forwards it to `QuestProgressRecorder.onItemCraft`, which accumulates partial
batches through `QuestProgress.increaseProgress` and caps progress at the required amount.

Native greenrobot `POSTING` dispatch runs on the publishing thread. This change introduces no worker or scheduler
transfer. Pre-existing Folia concerns remain: Tree Feller accesses neighboring
loaded blocks without explicit region transfer; synchronous level-up subscribers
can access a player while entity death runs in another entity's region.
New ports and immutable snapshots do not solve those scheduling concerns.
