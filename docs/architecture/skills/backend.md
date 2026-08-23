# Backend Skill System

> Part of the [Skill Progress System](README.md). See also: [abilities.md](abilities.md), [persistence.md](persistence.md), [events.md](events.md).

## 1. `SkillProgressionService`

### 1.1 Responsibility

The core Skill System manages the actual progression of a player's skills.

The central component is `SkillProgressionService`.

It is responsible for:

1. determining the player's current skill level,
2. calculating ability-based XP modifiers,
3. loading or creating the corresponding Skill,
4. adding the resulting experience,
5. detecting level-ups,
6. and publishing progression events.

### 1.2 Dependencies

```
SkillProgressionService
│
├── ExperienceCurve
│
├── AbilityService
│
├── SkillCache
│
└── EventBus
```

`SkillProgressionService` deliberately does not know where the skill is persisted or where the experience originated.

The source of the experience is represented by `XpSource`.

Persistence details (`SkillCache` → DAO → JOOQ → SQLite) are documented in [persistence.md](persistence.md). 
Ability resolution (`AbilityService`) is documented in [abilities.md](abilities.md).

### 1.3 Experience Flow

When experience is awarded, the following process is executed:

```
addExperience(player, amount, skillType, source)
        │
        ▼
Get current skill level
        │
        ▼
AbilityService
        │
        └── Resolve XP multiplier
        │
        ▼
Calculate final XP
        │
        ▼
Load Skill from SkillCache
        │
        ├── Existing Skill → use it
        │
        └── Missing Skill → create level 1 Skill
        │
        ▼
Skill.addExperience(...)
        │
        ├── Update experience
        ├── Calculate level-ups
        └── Create LevelUpResult
        │
        ▼
Publish ExperienceGainEvent
        │
        ▼
Was a level-up achieved?
        │
        ├── No → finished
        │
        └── Yes
             │
             ▼
       Publish LevelUpEvent
```

The published events are documented in full in [events.md](events.md).

### 1.4 XP Calculation

Before experience is added to the skill, the corresponding ability modifier is resolved.

```java
double multiplier = abilityService.getXpMultiplier(
    skillType,
    getLevel(player, skillType)
);
```

The multiplier is applied to the original XP amount.

A multiplier below `1.0` is currently clamped to `1.0`.

```
base XP
   │
   ▼
Ability XP Multiplier
   │
   ▼
final XP
   │
   ▼
Skill.addExperience(...)
```

This means abilities can increase XP gain without the `Skill` entity itself knowing anything about abilities. 
See [abilities.md § Ability System](abilities.md#1-ability-system) for how the multiplier is resolved.

---

## 2. `Skill` (Domain Entity)

### 2.1 Responsibility

`Skill` represents the player's progression state for one `SkillType`.

It contains:

```
Skill
├── SkillType
├── abilityLevel
└── currentExperience
```

`Skill` owns the actual XP-to-level transition.

It does not know:

* about players,
* about persistence,
* about Bukkit,
* about abilities,
* or about events.

This keeps the progression rules inside the domain object.

### 2.2 Level-Up Calculation

When experience is added:

```
currentExperience += amount
        │
        ▼
XP requirement for current level reached?
        │
   ┌────┴────┐
   │         │
  No        Yes
   │         │
   │         ▼
   │     subtract required XP
   │         │
   │         ▼
   │     increase level
   │         │
   │         │
   │         │
   └─────────┘
             │
             ▼
        LevelUpResult
```

Multiple levels can therefore be gained from a single XP award.

The remaining XP is carried over to the next level.

---

## 3. Experience Curves

### 3.1 Responsibility

`ExperienceCurve` defines how much experience is required for the next skill level.

The progression system does not depend on a concrete curve implementation.

```
ExperienceCurve
├── LinearExperienceCurve
└── ExponentialExperienceCurve
```

This allows the progression model to remain independent of the actual progression formula.

### 3.2 Configuration

`ExperienceCurveConfigLoader` creates the configured curve implementation from YAML.

```
YAML
 │
 ▼
ExperienceCurveConfigLoader
 │
 ├── LINEAR
 │      └── LinearExperienceCurve
 │
 └── EXPONENTIAL
        └── ExponentialExperienceCurve
```

Invalid configuration results in a configuration exception instead of silently falling back to another curve.