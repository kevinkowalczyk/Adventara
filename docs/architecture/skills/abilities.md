# Ability System

> Part of the [Skills System documentation](index.md).

## Configuration and registry

`AbilityConfigLoader` parses a hierarchy of skill, ability, and level values. It validates enum names, numeric values, levels of at least one, non-empty level maps, and a level-one baseline.

The application services build the framework-independent `AbilityDefinitionIndex` from the `List<AbilityDefinition>` bean; there is no registry bean. The index snapshots definitions as:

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

`AbilityQueryService` implements `AbilityCatalogQuery` (configured abilities and levels) and `AbilityCheckQuery` (per player):

- `rollChance(player, skill, ability)` for every `CHANCE_PERCENT` ability, including double drops, lifesteal and critical chance;
- `valueOf(player, skill, ability)`, such as the critical damage multiplier;
- `isActive(player, ability)` for timed effects.

The skill level is read internally; a skill that is not cached counts as level one. Rolls compare a `RandomGenerator` with the configured decimal probability (injectable for tests). `rollChance` rejects ability types whose format is not `CHANCE_PERCENT`.

The XP multiplier and upgrade comparison belong to progression: `SkillProgressionService` reads the multiplier and `AbilityUpgradePolicy` decides improvements.

## Active abilities

`ActivatableAbility` (domain record) describes an on-demand ability's skill, type and active duration, and derives unlock state and cooldown from the configured value at the player's level. The list `ActivatableAbility.ALL` replaces the former per-ability beans.

The current active abilities are:

| Ability | Skill | Active duration | Configured value represents |
|---|---|---:|---|
| Tree Feller | Woodcutting | 15 seconds | cooldown seconds |
| Super Breaker | Mining | 15 seconds | cooldown seconds |

An ability is unlocked when its applicable configured value is greater than zero.

## Activation pipeline

`AbilityActivationService` (`AbilityActivationUseCase`) returns an `ActivationOutcome` carrying the result and, for `ON_COOLDOWN`, the remaining cooldown:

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

`AbilityActivationUseCase.activatableAbilities()` lists the triggerable abilities for command suggestions.

## Temporary state

`InMemoryActiveAbilityEffectStore` (`ActiveAbilityEffectStore`) and `InMemoryAbilityCooldownStore` (`AbilityCooldownStore`) store timestamps and durations per player and ability in concurrent maps. Expiration is calculated lazily from `Instant.now()`.

This design is simple and avoids scheduler-per-effect overhead. Its trade-offs are:

- state does not survive restart;
- expired entries are not currently removed periodically;
- wall-clock time is consulted on every query.

That is appropriate for short gameplay effects, but long-lived or restart-persistent abilities would need another implementation behind the same ports.

## Read-only menu data

`SkillMilestoneQueryService` aggregates `AbilityCatalogQuery` thresholds across a skill into
an immutable navigable map of `AbilityUpgradeView` lists. Abilities have enum order within each
level, and repeated identical values do not form another milestone. A first threshold has no
previous value; subsequent entries carry both values. This preview lists configured changes,
including decreases or unlocks from a zero baseline; it does not run the gameplay improvement
policy or publish `AbilityUpgradeEvent`.

`AbilityCooldownQueryService` reads the existing `AbilityCooldownStore` and clamps expired/
negative durations to zero. Reading never triggers, extends or removes a cooldown. The UI
rounds remaining fractions up to the next second. `AbilityValueFormat` renders numeric values
with the root locale so English menu numbers do not depend on the server's locale.
