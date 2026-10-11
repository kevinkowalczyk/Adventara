# Minecraft Integration

> Part of the [Skills System documentation](index.md).

Minecraft adapters translate Paper objects and events into domain inputs and apply resolved ability values back to the game.

## Block and entity XP

Bukkit adapters capture a `BlockSource` or `EnemyKey` while the original object
is still available. Separate quest and skill ports classify these immutable
values. `GameplayProgressService` publishes a quest event when a target is present
and awards the independently resolved skill reward exactly once per invocation.
It does not query a destroyed block or dead entity afterward.

The pure vanilla skill tables retain all base XP values. Explicit entries take
precedence over LOGS and WOOL tag fallbacks; explicit unrewarded dirt and grass
remain unrewarded. Quest recognition does not depend on a skill reward.

## Block ability registries

`BlockBreakHandlerRegistry` runs every `BlockBreakHandler` supporting its `SkillExperienceReward`:

- `MiningBlockHandler` rolls `DOUBLE_DROP_CHANCE` for Mining;
- `WoodcuttingBlockHandler` rolls the same ability for Woodcutting and invokes Tree Feller while its effect is active.

Double drops are implemented by asking the block for its natural drops with the player's current tool and spawning an additional copy.

`BlockDamageHandlerRegistry` handles special block-damage behavior. `SuperBreakerHandler` recognizes mapped Mining blocks while the effect is active, republishes the synthetic break through `BlockBreakEventPublisher`, and breaks the block naturally.

The shared publisher captures synthetic sources before `breakNaturally` and uses the same quest/XP coordination as regular block actions. It does not rerun tracker or maturity filters: the normal listener performs those checks, Tree Feller retains its natural-block check, and Super Breaker retains its existing eligibility behavior. No new filter or scheduler switch is introduced by this refactoring.

## Tree Feller

`TreeFellingService` performs a breadth-first search through connected logs:

- explores loaded neighboring blocks only;
- searches sideways and upward in a 3×2×3 neighborhood;
- skips player-placed blocks using `BlockTrackerService`;
- caps automatic breaking at 50 blocks;
- publishes each additional block once before breaking it naturally;
- excludes the triggering block, which is handled by the regular break listener.

The safety limit bounds one activation's tick cost. The trade-off is that unusually large trees may be only partially felled.

## Combat pipeline

`EntityDamageHandlerRegistry` separates calculation from post-damage effects:

```text
base damage
    │
    ▼
DamageModifier list
    └─ CriticalStrikeHandler
           ├─ roll critical chance
           └─ multiply damage
    │
    ▼
final DamageContext
    │
    ▼
DamageEffect list
    └─ LifestealEffect
           ├─ roll lifesteal chance
           ├─ heal 20% of dealt damage
           └─ clamp to maximum health
```

`DamageFeedbackService` renders floating Kyori text, sounds, and particles for damage, critical hits, and healing. Temporary text displays are removed one second later.

## Permanent passive effects

`PassiveAbilityListener` is a platform-free level-up event bridge in
`skills.infrastructure.listener`. It delegates threshold selection to
`PassiveAbilityUseCase` (`PassiveAbilityService`), which submits UUID/ability/value assignments through
`PassiveEffectPort`. `BukkitPassiveEffectAdapter` resolves the existing
`AbilityEffectRegistry` and applies each registered effect in the player entity
scheduler, reporting execution, disconnect/retirement, unsupported abilities or
failures. See [the complete contract](passive-effects.md).

Current permanent effects are:

- maximum health, applied as base health multiplied by the configured value;
- attack damage, applied as base damage multiplied by the configured value.

Configuration may contain other abilities without a permanent `AbilityEffect`; those are simply handled elsewhere or ignored by this registry.

## XP feedback

`SkillFeedbackListener` schedules presentation on the Bukkit scheduler. It shows a level-up message and sound when appropriate and delegates XP display to `BossBarTracker`.

One boss bar per player is reused across skill types. Its color, name, level, and progress are refreshed for each event. The previous hide task is cancelled and replaced, so rapid XP gains keep the bar visible until three seconds after the latest update.

Player-leave events remove cached boss-bar state and cancel pending hide tasks.

## Active ability command boundary

`TriggerAbilityCommand` invokes `AbilityActivationService` and translates `ActivationResult` into player feedback. Unlock, cooldown, and activation policy remains in the domain service rather than the command.

This keeps alternative triggers—items, keybind integrations, or menus—able to reuse the same rules.

## Skill menu

Skill and ability selections use three to six inventory rows according to their
item count. A border and unused slots use black stained glass panes, while small
selections are centered with space between icons. Four skills occupy a 27-slot
inventory. The ability level view retains its 54 slots and existing snake layout.

The controller renders and opens inventories in the player's scheduler context.
When changing inventory size, the menu retains its holder and replaces its
inventory. Close events from the replaced inventory do not remove the active
menu. Scheduled clicks check the exact inventory and current holder before acting;
the controller opens the replacement after rendering. Failed replacement openings
remove the menu registration. The back button uses the current inventory's bottom
row rather than a fixed slot belonging to a 54-slot inventory.
