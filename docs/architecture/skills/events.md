# Skill Progress Events

> Part of the [Skill Progress System](README.md). See also: [core.md](core.md), [minecraft-integration.md](minecraft-integration.md).

## 1. Consumed Events

The Skill System consumes progression-related core events through the `EventBus`.

### `BlockBrokenEvent`

Used to award skill XP originating from block breaking.

```
BlockBrokenEvent
    │
    └── AbilityGain
          ├── SkillType
          └── XP
```

### `EntityKillEvent`

Used to award combat-related skill XP.

Both events are published by the Minecraft integration layer — see [minecraft-integration.md § Publishing BlockBrokenEvent](minecraft-integration.md#5-publishing-blockbrokenevent) for the publishing side of `BlockBrokenEvent`.

---

## 2. Published Events

### `ExperienceGainEvent`

Published whenever experience is successfully processed.

Contains information about:

* player,
* final XP amount,
* skill type,
* XP source,
* resulting progression state.

```
SkillProgressionService
        │
        ▼
ExperienceGainEvent
```

### `LevelUpEvent`

Published when adding experience results in one or more level-ups.

```
SkillProgressionService
        │
        ├── LevelUpResult
        │
        └── levelsGained > 0
                  │
                  ▼
             LevelUpEvent
```

The event contains the previous and new level.

Both events are posted as part of the experience flow described in [core.md § Experience Flow](core.md#13-experience-flow).

---

## 3. Skill/Quest Decoupling

`BlockBrokenEvent` and `EntityKillEvent` are core events consumed independently by both the Skill System and the Quest (Progress) System.

```
EventBus
        │
        ├───────────────┐
        ▼               ▼
 Skill System       Quest System
```

Neither system calls the other directly. The Minecraft layer publishes one shared core event; each subsystem reacts to it on its own terms. See [minecraft-integration.md § Publishing BlockBrokenEvent](minecraft-integration.md#5-publishing-blockbrokenevent) for the publishing side, and the [Progress System's events documentation](../progress/events.md) for how the Quest side consumes the same events.

---

## 4. Event Flow Summary

```
Minecraft Event
      │
      ▼
Minecraft Mapper
      │
      ▼
Core Event
      │
      ├───────────────┐
      ▼               ▼
Skill System      Quest System
      │
      ▼
SkillProgressionService
      │
      ├── AbilityService
      ├── SkillCache
      ├── ExperienceCurve
      └── EventBus
             │
             ├── ExperienceGainEvent
             └── LevelUpEvent
```