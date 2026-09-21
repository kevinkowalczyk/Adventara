# Progression Domain

> Part of the [Skills System documentation](README.md).

## `Skill`

One `Skill` stores:

```text
skill type
current level
experience accumulated toward the next level
```

New skills start at level 1 with zero XP. `addExperience` ignores non-positive amounts, adds valid XP, and repeatedly applies the configured curve until the remaining XP is below the next threshold. A single award can therefore grant several levels while carrying excess XP forward.

The operation returns `LevelUpResult`, containing levels gained, resulting level, remaining XP, and the requirement for the next level.

Mutation and `snapshot()` are synchronized. This makes the pair of persistent fields coherent when an asynchronous save overlaps a main-thread XP award.

## Progression service

`SkillProgressionServiceImpl.addExperience` performs the complete domain use case:

1. read the current skill level;
2. resolve the configured XP multiplier;
3. clamp the multiplier to at least `1.0`;
4. round the multiplied XP to an integer;
5. obtain or create the cached skill;
6. apply XP through the domain entity;
7. mark aggregate player data dirty;
8. publish progression events.

Missing skills are created lazily. Read-only `getLevel` returns the default level 1 without inserting a cache entry, while the first XP award creates and caches the entity.

`getSkills` returns only skills currently represented in the cache; it does not synthesize all enum values.

## Experience sources

`XpSource` records why XP was awarded:

- `BLOCK_BREAK`;
- `ENTITY_KILL`;
- `QUEST_REWARD`.

The source is informational and travels with `ExperienceGainEvent`. The progression calculation itself is source-independent.

## Experience curves

`ExperienceCurve` abstracts the amount needed to advance from a level.

### Linear

```text
required XP = base + increment × (level - 1)
```

### Exponential

```text
required XP = round(base × increment^(level - 1))
```

`ExperienceCurveConfigLoader` selects the implementation from YAML. It requires a positive base and a non-negative increment and rejects unknown curve types.

Keeping the curve behind an interface lets progression and tests use the same level-up algorithm with different balancing policies.

## Ability upgrade detection

After a level-up, the service inspects every ability configured for that skill. `AbilityService.getUpgrade` compares the applicable value before and after the level change.

Direction is ability-specific:

- `HIGHER_IS_BETTER` publishes an upgrade when the value increases;
- `LOWER_IS_BETTER` publishes an upgrade when the value decreases, as with cooldown durations.

Only a real improvement emits `AbilityUpgradeEvent`; crossing levels without a configured value change stays silent.
