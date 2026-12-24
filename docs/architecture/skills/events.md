# Events and Cross-Feature Integration

> Part of the [Skills System documentation](index.md).

## Execution model

Skill services publish through `DomainEventPublisher`; listeners declare
`@Subscribe` methods registered through their own lifecycle hooks. The shared greenrobot transport invokes handlers synchronously
on the publishing thread. It separates features but does not switch execution contexts.

Gameplay actions retain the incoming Bukkit entity or region context. `GameplayProgressService` introduces no scheduler switch. Subscribers touching another entity must retain their own explicit scheduler boundary.

## Gameplay coordination

`GameplayProgressService` publishes `BlockBrokenEvent` or `EntityKillEvent` for quest
and achievement consumers and then calls its outbound port `ActionExperiencePort`.
`SkillActionExperienceAdapter` implements the port: it resolves the source through the
block/enemy skill-reward queries and calls `SkillExperienceRecorder.addExperience` with
`BLOCK_BREAK` or `ENTITY_KILL`. Gameplay therefore does not know the skills feature.

The old `SkillsListener` and the XP fields in these events have been removed.
Reposting such an event therefore cannot award XP again. Unsupported sources and
passive animals without combat rewards do not trigger an XP call. XP assignment
failures are logged without stopping an already eligible synthetic break,
preserving the former EventBus subscriber isolation.

`ExperienceGainEvent` remains the result of an actual progression mutation, not
a request to award XP. See [target resolution](../progress/target-resolution.md).

## Published progression events

### `ExperienceGainEvent`

Published after every processed `addExperience` call. It carries player, the awarded `scaledAmount` in hundredths of an XP, skill type, source, and `LevelUpResult`. The result's XP fields use the same units. The boss-bar presentation uses the result as a complete post-update projection and formats its numbers as ordinary XP.

### `LevelUpEvent`

Published when one award increases the level by one or more. It contains the old and final level rather than one event per intermediate level.

Direct consumers include:

- quest lifecycle, which re-evaluates skill requirements;
- passive effect selection, which submits highest-reached definition values through
  a UUID-based effect port; the Bukkit adapter schedules registered effects for the player;
- notifications and skill feedback.

### `AbilityUpgradeEvent`

Published for each configured ability whose applicable value improves across a level-up. It includes the ability type and before/after values for presentation.

## Event order

For an XP award that levels up, publication order is:

1. `ExperienceGainEvent`;
2. `LevelUpEvent`;
3. zero or more `AbilityUpgradeEvent` instances.

Because dispatch is synchronous, quest requirement evaluation triggered by `LevelUpEvent` completes before ability-upgrade publication continues.

## Quest integration

The skill subsystem does not know quests. `SkillLevelQuestUnlockListener`, owned by the quest feature, reacts to `LevelUpEvent` and asks `QuestUnlockUseCase.unlockEligible` to re-evaluate currently playable locked quests.

Quest rewards can feed back into progression through `XpSource.QUEST_REWARD`, but the progression service treats those awards like any other source.

This event boundary prevents a circular compile-time dependency between skill calculations and quest requirement implementations.

## Debug integration

Experience, level-up, and ability-upgrade events implement `DebuggableEvent`. They expose stable, compact descriptions to the player debug logger while keeping console formatting outside the domain.
