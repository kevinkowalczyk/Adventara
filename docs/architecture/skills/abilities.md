# Ability System

> Part of the [Skills System documentation](index.md).

## Configuration and registry

`AbilityConfigLoader` parses a hierarchy of skill, ability, and level values. It validates enum names, numeric values, levels of at least one, non-empty level maps, and a level-one baseline.

`AbilityRegistry` delegates to the framework-independent `AbilityDefinitionIndex`,
also used by the passive application service. The index snapshots definitions as:

```text
SkillType -> AbilityType -> sorted level -> AbilityValue
```

A lookup uses `floorEntry(playerLevel)`, returning the highest configured threshold the player has reached (not the numerically largest value). Sparse configuration is therefore inherited until the next threshold. Duplicate skill/ability definitions retain the existing last-definition-wins behavior. Threshold maps and exposed views are now immutable startup snapshots.

The loader's reported line counter is approximate when YAML comments occupy their own lines; configuration paths remain the reliable part of an error message.

## Ability values

`AbilityType` associates each ability with a display format and an improvement direction. Current capabilities include:

- double-drop and XP chances/multipliers;
- maximum health and attack damage;
- Tree Feller and Super Breaker cooldowns;
- critical chance and damage;
- lifesteal;
- auto-plant chance configuration.

Not every configured type has a Minecraft effect implementation. The registry describes values; concrete handlers decide which values affect gameplay.

For scheduled player attributes, see [Passive effect selection and application](passive-effects.md).

## Gameplay value resolution

`AbilityService` provides domain-level queries:

- percentage chance rolls;
- XP multiplier;
- critical chance and multiplier;
- lifesteal roll;
- raw applicable value;
- upgrade comparison.

Chance rolls compare `Random.nextDouble()` with the configured decimal probability. `rollChance` rejects ability types whose format is not `CHANCE_PERCENT`.

## Active abilities

`SkillAbility` describes an executable ability's skill, type, unlock rule, active duration, cooldown, and activation behavior.

The current active abilities are:

| Ability | Skill | Active duration | Configured value represents |
|---|---|---:|---|
| Tree Feller | Woodcutting | 15 seconds | cooldown seconds |
| Super Breaker | Mining | 15 seconds | cooldown seconds |

An ability is unlocked when its applicable configured value is greater than zero.

## Activation pipeline

`AbilityActivationService` returns an explicit result:

```text
find ability
  └─ missing -> ABILITY_NOT_FOUND
read player skill level
  └─ locked -> LOCKED
check cooldown
  └─ unavailable -> ON_COOLDOWN
activate effect
trigger cooldown
  └─ ACTIVATED
```

Registration uses one implementation per `AbilityType`; duplicate active ability beans fail map construction rather than choosing arbitrarily.

## Temporary state

`InMemoryActiveEffectServiceImpl` and `InMemoryCooldownServiceImpl` store timestamps and durations per player and ability in concurrent maps. Expiration is calculated lazily from `Instant.now()`.

This design is simple and avoids scheduler-per-effect overhead. Its trade-offs are:

- state does not survive restart;
- expired entries are not currently removed periodically;
- wall-clock time is consulted on every query.

That is appropriate for short gameplay effects, but long-lived or restart-persistent abilities would need another implementation behind the same interfaces.
