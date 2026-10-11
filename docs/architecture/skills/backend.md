# Progression Domain

> Part of the [Skills System documentation](index.md).

## `Skill`

One `Skill` stores:

```text
skill type
current level
experience accumulated toward the next level
```

New skills start at level 1 with zero XP. `addExperience` ignores non-positive amounts, adds valid XP, and repeatedly applies the configured curve until the remaining XP is below the next threshold. A single award can therefore grant several levels while carrying excess XP forward.

The domain stores experience as `long` values in hundredths of an XP. `Experience.UNITS_PER_XP` defines the scale: `120` units represent `1.2 XP`. This retains fractional awards across repeated gains.

The operation returns `LevelUpResult`, containing levels gained, resulting level, remaining XP, and the requirement for the next level.

Mutation and `snapshot()` are synchronized. This makes the pair of persistent fields coherent when an asynchronous save overlaps a main-thread XP award.

## Progression service

`SkillProgressionService.addExperience` (`SkillExperienceRecorder`) performs the complete use case on the `SkillStore` port:

1. read the current skill level;
2. resolve the configured XP multiplier;
3. clamp the multiplier to at least `1.0`;
4. convert the whole-XP input to stored units and apply the multiplier, rounding to the nearest hundredth of an XP when necessary;
5. obtain or create the cached skill;
6. apply XP through the domain entity;
7. mark aggregate player data dirty;
8. publish progression events.

Missing skills are created lazily and atomically by `SkillStore.getOrCreate`. Reads never insert cache entries: `SkillQueryService.levelOf` reports 0 for a skill that is not cached, while progress views and the internal multiplier and ability checks treat it as a new level-one skill.

`SkillSnapshotQuery` returns only the skills currently represented in the cache, in `SkillType` order, as immutable snapshots. `SkillProgressQuery.progressOf` synthesizes all enum values with defaults for the menu, `loadedProgressOf` lists only cached skills for `/skill <player>`.

`SkillAdministration.setLevel` keeps XP unchanged, publishes `LevelUpEvent` only when the level rises and publishes no ability upgrade events. Passive effects follow through the level-up listener.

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

`ExperienceCurveConfigLoader` (`skills.infrastructure.definition`) selects the implementation from YAML. It requires a positive base and a non-negative increment and rejects unknown curve types.

Curve configuration remains in whole XP; each curve returns its threshold in stored units. For the exponential curve, the threshold is rounded to a whole XP before scaling, preserving its existing balancing rule.

Keeping the curve behind an interface lets progression and tests use the same level-up algorithm with different balancing policies.

## Ability upgrade detection

After a level-up, `AbilityUpgradePolicy` (domain) inspects every ability configured for that skill and compares the applicable value before and after the level change.

Direction is ability-specific:

- `HIGHER_IS_BETTER` publishes an upgrade when the value increases;
- `LOWER_IS_BETTER` publishes an upgrade when the value decreases, as with cooldown durations.

Only a real improvement emits `AbilityUpgradeEvent`; crossing levels without a configured value change stays silent.
