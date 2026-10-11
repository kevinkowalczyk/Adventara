# Passive Effect Selection and Application

> Part of the [Skills System documentation](index.md).

## Boundaries and selection

`PassiveAbilityService` (inbound `PassiveAbilityUseCase.applyEffects`) owns selection and submission; selection itself is private. Its immutable
`AbilityDefinitionIndex` chooses the greatest configured level threshold no
higher than the current player level, independently for each ability and skill.
The same index is built by the ability query and progression services, avoiding a
second threshold algorithm. Sparse levels inherit the previous threshold; a
missing definition or below-baseline level produces no assignment. Duplicate
skill/ability definitions still use the last entire definition, without merging
thresholds from earlier duplicates.

`selectEffects` returns an immutable map in ability enum order. `applyEffects`
submits each selected UUID/ability/value once through the single `PassiveEffectPort`
and returns per-ability stages. One synchronous or asynchronous port failure does
not stop other abilities. No retry or balancing change is introduced.

## Scheduling and actual outcomes

The port may be called from any thread. `BukkitPassiveEffectAdapter` owns the
player-scheduler boundary and always uses the receiving entity's scheduler.
Before changing attributes it verifies that the originally scheduled player is
still online, still the player for that UUID, and owned by the execution context.
A reconnect cannot redirect an old queued assignment to a replacement player.

Results distinguish APPLIED, PLAYER_UNAVAILABLE, UNSUPPORTED and FAILED. Task
acceptance alone is never APPLIED. A retired entity completes as unavailable;
retirement completion is dispatched away from the entity's critical retirement
callback. Missing required attributes and scheduler/application errors are failed
attempts. Absent registry mappings are unsupported, preserving the old behavior
of skipping abilities implemented through other gameplay mechanisms. Result
callbacks must not assume they run in a player context.

## Replacement rather than stacking

The existing Bukkit effect registry and effect classes stay in the adapter layer.
No per-effect ports are added. The MAX_HEALTH effect sets its base value to
`20.0 * multiplier`; ATTACK_DAMAGE sets its base to `1.0 * multiplier`. These are
absolute assignments to fixed original bases, not incremental bonuses. Repeating
the same state therefore gives the same desired base values, with no new or
stacked attribute modifiers. Existing external modifiers are untouched; external
base-value changes remain overwritten as before. Current health is not adjusted.

An ability omitted by selection is left unchanged. This refactoring does not
introduce clearing on configuration reload, respec or skill removal.

## Events and restoration boundary

The existing trigger remains `LevelUpEvent`; `PassiveAbilityListener` (`skills.infrastructure.listener`) only binds that
event to the application service and observes outcomes. The listener registers its native
`@Subscribe` handlers in `@PostConstruct` and unregisters them in `@PreDestroy`.
The new level determines the selected state; existing XP/level-up/ability-upgrade
publication rules are unchanged.

Inspection found no existing replay of passive effects after player-data loading,
rejoin, respawn or a definition reload. This issue deliberately does not introduce
one. A separate restoration feature must define its trigger, readiness and
session boundaries before reapplying all loaded skill states. Bukkit may retain
some attribute state across sessions; that is not an application restoration
guarantee.

## Verification and remaining limits

Neutral tests cover threshold boundaries, multiple abilities, last-definition
wins, immutable snapshots, absent definitions, repeatable replacement requests,
per-effect outcomes and failures. Event-binding tests use a real EventBus and
neutral effect implementation, without Bukkit mocks. Existing skill tests and
architecture checks guard the remaining behavior and package dependencies.

A server test should check health/damage values at threshold changes, repeated
application without stacking, async XP producers, offline/retired players and
missing attributes. This implementation does not add a durable effect queue or
new player-data restoration behavior.
