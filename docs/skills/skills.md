# Skill Progress System

## Responsibility

The Skill Progress System manages player skill progression independently of Minecraft.

It is responsible for:

* tracking skill levels and experience, 
* calculating experience requirements, 
* applying skill-based ability modifiers, 
* resolving abilities based on the player's skill level, 
* handling active abilities, cooldowns and temporary effects, 
* publishing progression events, 
* and providing the Minecraft integration layer with a framework-independent API.

The core skill system has no dependency on **Bukkit or Minecraft classes**.

Minecraft-specific events and objects are translated into core events by the Minecraft integration layer.

# Architecture
The system is split into three layers:

```
┌─────────────────────────────────────────────┐
│              Minecraft Layer               │
│                                             │
│  Bukkit Events / Player / Block / Material  │
│                    │                        │
│                    ▼                        │
│            Event / Mapping Layer            │
└────────────────────┬────────────────────────┘
                     │
                     │ Core Events
                     ▼
┌─────────────────────────────────────────────┐
│                 Core Layer                 │
│                                             │
│  Skill Progression                          │
│  Ability System                             │
│  Experience Curves                          │
│  Events                                     │
│                                             │
│              no Bukkit dependency           │
└────────────────────┬────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────┐
│              Persistence Layer              │
│                                             │
│              Skill Cache / DAO              │
└─────────────────────────────────────────────┘
```

The Minecraft layer is therefore a Presentation around the core system rather than part of the skill domain itself.

# Core Skill System

## Responsibility

The core Skill System manages the actual progression of a player's skills.

The central component is `SkillProgressionService`.

It is responsible for:

1. determining the player's current skill level,  
2. calculating ability-based XP modifiers,  
3. loading or creating the corresponding Skill,  
4. adding the resulting experience,  
5. detecting level-ups  
6. and publishing progression events.  

## Dependencies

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

The source of the experience is represented by XpSource.

## Experience Flow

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


## XP Calculation

Before experience is added to the skill, the corresponding ability modifier is resolved.

```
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

# Skill

## Responsibility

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

## Level-Up Calculation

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

# Experience Curves

## Responsibility

`ExperienceCurve` defines how much experience is required for a specific skill level.

The progression system does not depend on a concrete curve implementation.

```
ExperienceCurve
├── LinearExperienceCurve
└── ExponentialExperienceCurve
```

This allows the progression model to remain independent of the actual progression formula.

## Configuration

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


# Ability System

## Responsibility

The Ability System resolves and executes abilities associated with skills.

Abilities are defined independently of the skill progression logic.

The main components are:

```
AbilityService
│
└── AbilityRegistry
       │
       └── Ability definitions
```

The `AbilityService` provides the high-level API used by other core components.

Examples include:
```
getXpMultiplier(...)
rollDoubleDrop(...)
fellWholeTree(...)
getAbilityValue(...)
```

# Ability Registry

## Responsibility

`AbilityRegistry` stores the configured ability values indexed by:

```
SkillType
    │
    └── AbilityType
            │
            └── Skill Level → AbilityValue
```

Conceptually:
```
MINING
│
├── XP_MULTIPLIER
│   ├── Level 1 → 1.0
│   ├── Level 5 → 1.1
│   └── Level 10 → 1.2
│
└── DOUBLE_DROP_CHANCE
    ├── Level 1 → 0.0
    ├── Level 5 → 0.1
    └── Level 10 → 0.2
```

When an ability is requested, the registry resolves the **highest configured level that is applicable to the player's current level**.

For example:

```
Configured:
Level 1  → 1.0
Level 5  → 1.1
Level 10 → 1.2

Player Level: 7

Resolved value:
Level 5 → 1.1
```

This allows sparse ability configurations without requiring a value for every individual level.


## Ability Configuration

`AbilityConfigLoader` converts the YAML representation into `AbilityDefinition` objects.

```
YAML
 │
 ▼
AbilityConfigLoader
 │
 ├── Parse SkillType
 ├── Parse AbilityType
 ├── Parse level/value mappings
 ├── Validate levels
 └── Validate baseline level
 │
 ▼
AbilityDefinition
 │
 ▼
AbilityRegistry
```

Every configured ability currently requires a baseline value for level `1`.

Invalid configuration is rejected during loading.

Examples of invalid configuration include:

* unknown skill types, 
* unknown ability types, 
* missing ability levels, 
* invalid levels below `1`, 
* non-numeric ability values, 
* missing level `1`, 
* unsupported values/types.

# Active Abilities

Some abilities are not passive modifiers but temporary effects.

Examples include:

```
SuperBreaker
TreeFeller
```

The `SkillAbility` abstraction represents such executable abilities.

An ability defines:

```
SkillAbility
├── skillType()
├── abilityType()
├── getCooldown()
├── getActiveDuration()
├── isUnlocked(level)
└── activate(player)
```

The activation process is handled separately by `AbilityActivationService`.

## Ability Activation

### Process

```
activate(player, abilityType)
│
▼
Find SkillAbility
│
├── Not found → ABILITY_NOT_FOUND
│
▼
Get player's skill level
│
▼
Is ability unlocked?
│
├── No → LOCKED
│
▼
Is cooldown available?
│
├── No → ON_COOLDOWN
│
▼
Ability.activate(player)
│
▼
Trigger cooldown
│
▼
ACTIVATED
```

`AbilityActivationService` therefore coordinates the activation process but does not implement the concrete ability behavior itself.

# Active Effects

`ActiveEffectService` tracks temporary effects independently of the concrete ability.

The current implementation uses an in-memory store:

```
InMemoryActiveEffectServiceImpl
│
└── Player
│
└── AbilityType
│
├── activatedAt
└── duration
```

An effect is considered active while:

```
current time < activatedAt + duration
```

This allows concrete abilities such as `SuperBreakerAbility` to simply activate an effect without managing expiration themselves.

# Cooldowns

Cooldown handling follows the same separation principle.

```
CooldownService
│
▼
InMemoryCooldownServiceImpl
│
└── Player
│
└── AbilityType
│
├── activatedAt
└── duration
```

The activation service only asks:

Is the ability available?

and:

Trigger the cooldown.

It does not need to know how cooldown state is stored.

# Minecraft Integration

## Responsibility

The Minecraft layer translates Bukkit events and Minecraft objects into framework-independent core events.

It is responsible for:

* listening to Bukkit events, 
* resolving Minecraft blocks/entities, 
* mapping them to skill-related information, 
* invoking concrete Minecraft handlers, 
* publishing core events.

The core system never receives `Block`, `Player`, `Material` or other Bukkit objects.

# Block Break Flow

The complete block-break flow is:

```
Player breaks block
        │
        ▼
BlockBreakListener
        │
        ├── BlockTrackerService
        │       │
        │       └── Was block generated/placed by system?
        │
        ├── Yes → ignore
        │
        └── No
             │
             ▼
        BlockMapper
             │
             ├── Resolve Material
             ├── SkillType
             ├── QuestTargetType
             └── Base XP
             │
             ▼
        BlockBreakMapping
             │
             ├───────────────┐
             ▼               ▼
     HandlerRegistry    BlockBreakEventPublisher
             │               │
             ▼               ▼
      Ability logic     BlockBrokenEvent
```

The `BlockBreakListener` is therefore an adapter and coordinator. It does not contain the skill progression logic itself.

# BlockMapper

## Responsibility

`BlockMapper` converts Minecraft `Material` values into domain-relevant block-break information.

Example:
```
Material.STONE
      │
      ▼
BlockBreakMapping
      │
      ├── SkillType → MINING
      ├── QuestTargetType → STONE
      └── XP → 1
```

For explicitly configured materials, a predefined mapping is used.

For generic log blocks, the mapper can additionally use the Bukkit `Tag.LOGS` tag.

Unknown materials result in:
```
Optional.empty()
```

This prevents unsupported blocks from entering the skill/quest progression pipeline.


# Block Handlers

The `BlockBreakHandlerRegistry` selects the appropriate handler based on the mapped skill.

Conceptually:

```
BlockBreakMapping
       │
       ▼
BlockBreakHandlerRegistry
       │
       ├── MINING
       │      └── MiningBlockHandler
       │             └── Double Drop Roll
       │
       └── WOODCUTTING
              └── WoodcuttingBlockHandler
                     └── Tree Feller
```
The handler can therefore apply skill-specific Minecraft behavior before the generic `BlockBrokenEvent` is published.

# BlockBrokenEvent

After the Minecraft-specific block handling has completed, the integration layer publishes a core `BlockBrokenEvent`.

```
BlockBreakEventPublisher
        │
        ▼
EventBus
        │
        ├───────────────┐
        ▼               ▼
 Skill System       Quest System
```

This is an important architectural boundary.

The Minecraft layer does not directly call:
```
SkillProgressionService
```

or:

```
QuestProgressService
```

Instead, both systems react to the same core event.

This keeps the systems decoupled.

# Persistence

The Skill System uses a cache as its runtime access layer.

```
SkillProgressionService
        │
        ▼
    SkillCache
        │
        ▼
Skill Persistence / DAO
        │
        ▼
       JOOQ
        │
        ▼
      SQLite
```

The progression service therefore does not directly access JOOQ or SQLite.

The cache acts as the runtime representation while persistence is handled by the persistence layer.

# Events
## Receives

The Skill System consumes progression-related core events through the `EventBus`.

`BlockBrokenEvent`  
Used to award skill XP originating from block breaking.

```
BlockBrokenEvent
    │
    └── AbilityGain
          ├── SkillType
          └── XP
```

`EntityKillEvent`  
Used to award combat-related skill XP.

## Publishes
`ExperienceGainEvent`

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

`LevelUpEvent`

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

# Summary

The Skill Progress System follows an event-driven architecture with a strict separation between Minecraft integration and framework-independent game logic.

The typical flow is:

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

This separation keeps the core progression rules independent of Minecraft, 
allows Skill and Quest to evolve independently, 
and makes the system easier to test and extend.