# Events and Cross-Feature Integration

> Part of the [Skills System documentation](index.md).

## Execution model

Skill events use Guava `EventBus`, which invokes subscribers synchronously on the posting thread. It separates features but does not switch execution contexts.

Gameplay events normally originate on the Bukkit main thread. `SkillFeedbackListener` still schedules its Bukkit UI work through the Paper scheduler, making its thread requirement explicit.

## Consumed gameplay events

`SkillsListener` consumes:

- `BlockBrokenEvent`, using an optional mapped skill/XP gain and source `BLOCK_BREAK`;
- `EntityKillEvent`, using an optional mapped skill/XP gain and source `ENTITY_KILL`.

Events without an ability gain are ignored. Raw Bukkit materials and entity types are mapped before reaching the skills package.

The same events are independently consumed by the [Quest Progress system](../progress/events.md). One normalized gameplay fact can therefore advance both systems without direct coupling.

## Published progression events

### `ExperienceGainEvent`

Published after every processed `addExperience` call. It carries player, the awarded `scaledAmount` in hundredths of an XP, skill type, source, and `LevelUpResult`. The result's XP fields use the same units. The boss-bar presentation uses the result as a complete post-update projection and formats its numbers as ordinary XP.

### `LevelUpEvent`

Published when one award increases the level by one or more. It contains the old and final level rather than one event per intermediate level.

Direct consumers include:

- quest lifecycle, which re-evaluates skill requirements;
- passive Bukkit effects, which apply the highest current ability values;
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

The skill subsystem does not know quest definitions. `LevelUpListener` reacts to level changes and asks `QuestLifecycleService` to re-evaluate currently playable locked quests.

Quest rewards can feed back into progression through `XpSource.QUEST_REWARD`, but the progression service treats those awards like any other source.

This event boundary prevents a circular compile-time dependency between skill calculations and quest requirement implementations.

## Debug integration

Experience, level-up, and ability-upgrade events implement `DebuggableEvent`. They expose stable, compact descriptions to the player debug logger while keeping console formatting outside the domain.
