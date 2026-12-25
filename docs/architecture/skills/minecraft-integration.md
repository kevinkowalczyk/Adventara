# Minecraft Integration

> Part of the [Skills System documentation](index.md).

Minecraft adapters translate Paper objects and events into domain inputs and apply resolved ability values back to the game.

## Block and entity XP

Bukkit adapters capture a `BlockSource` or `EnemyKey` while the original object
is still available. Separate quest and skill ports classify these immutable
values. `GameplayProgressService` publishes one gameplay event per action
and then awards the independently resolved skill reward exactly once per invocation.
It does not query a destroyed block or dead entity afterward.

The pure vanilla skill tables retain all base XP values. Explicit entries take
precedence over LOGS and WOOL tag fallbacks; explicit unrewarded dirt and grass
remain unrewarded. Quest recognition does not depend on a skill reward.

## Block ability registries

`BlockBreakListener` in the shared `bukkit` package calls its `BlockBreakHook` before a natural break is
recorded. `BlockBreakHandlerRegistry` implements the hook and runs every `BlockBreakHandler` supporting its `SkillExperienceReward`:

- `MiningBlockHandler` rolls `DOUBLE_DROP_CHANCE` for Mining;
- `WoodcuttingBlockHandler` rolls the same ability for Woodcutting and invokes Tree Feller while its effect is active.

Double drops are implemented by asking the block for its natural drops with the player's current tool and spawning an additional copy.

`BlockDamageHandlerRegistry` handles special block-damage behavior. `SuperBreakerHandler` recognizes mapped Mining blocks while the effect is active, republishes the synthetic break through `BlockBreakEventPublisher`, and breaks the block naturally.

The shared publisher captures synthetic sources before `breakNaturally` and uses the same quest/XP coordination as regular block actions. It does not rerun tracker or maturity filters: the normal listener performs those checks, Tree Feller retains its natural-block check, and Super Breaker retains its existing eligibility behavior. No new filter or scheduler switch is introduced by this refactoring.

## Tree Feller

`TreeFellingService` performs a breadth-first search through connected logs:

- explores loaded neighboring blocks only;
- searches sideways and upward in a 3×2×3 neighborhood;
- skips player-placed blocks using `PlacedBlockQuery`;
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

`AbilityCommand` invokes `AbilityActivationService` and translates `ActivationResult` into player feedback. Unlock, cooldown, and activation policy remains in the domain service rather than the command.

This keeps alternative triggers—items, keybind integrations, or menus—able to reuse the same rules.

## Skill menus

`SkillMenuController` reads inbound queries and creates immutable card/detail views.
`SkillOverviewMenu` and `SkillDetailMenu` render them through `AdventaraMenu`, with shared
section tabs, close and hub-back buttons. `/skills` schedules inventory creation through
`PlatformTaskScheduler.executeForPlayer`; the hub opener is already in the player context.
Every click is cancelled and dispatched by the single `MenuClickListener`.

The overview uses a fixed order: Combat, Mining, Woodcutting, Farming. Cards show the current
level, a percentage bar, displayed XP (100 stored units per XP), the next configured milestone
and three highest vanilla XP sources. Source ties are ordered by display name; the catalogue
includes Any log and Any wool fallback entries, without changing gameplay XP awards.

Detail row 1 shows current ability values and the next changed threshold. Tree Feller and
Super Breaker show their configured base cooldown, active state and remaining cooldown.
Shift + Left-click delegates to `AbilityActivationUseCase`; every result goes through the
injected `MenuFeedback` bean and its FEEDBACK action-bar claim. The use case rechecks current
unlock/cooldown rules, so a stale card does not authorize an activation.

Rows 2–4 contain one skill-wide level road. `SnakeLayout` retains its legacy overload and
supports a bounded three-row, seven-column shape. Its 15 nodes per page leave the header,
ability row, content border and toolbar free. Plain past/future nodes are tooltip-free lime/
gray panes. Current level is a glinting Nether star with XP; thresholds are experience bottles
listing every configured change at that level, glinting when reached. The first page is selected
from the current level. The final page also displays ordinary future levels up to its boundary;
this is not a skill-level cap. Farming can show a road without any configured abilities.

While detail is open, a plugin-owned player entity task refreshes its view every 20 ticks,
including cooldowns and progress, without resetting the selected pages. It checks the exact
holder and player instance; close cancels the task, replacement/logout ends it, and plugin
shutdown cancels plugin-owned tasks. Renderers schedule no work themselves. Ability cards
beyond seven have their own cycling button in slot 51, independent of road paging.

Visual rendering, inventory protections and entity ownership need the checks in
[menu verification](menu-verification.md) on Paper and, where available, Folia.
