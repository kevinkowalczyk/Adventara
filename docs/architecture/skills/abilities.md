# Ability System

> Part of the [Skill Progress System](README.md). See also: [backend.md](backend.md), [minecraft-integration.md](minecraft-integration.md).

## 1. Ability System

### 1.1 Responsibility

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

`getXpMultiplier(...)` is consumed by `SkillProgressionService` during XP calculation — 
see [backend.md § XP Calculation](backend.md#14-xp-calculation). `rollDoubleDrop(...)` and `fellWholeTree(...)` are 
consumed by the Minecraft-side block handlers — see [minecraft-integration.md § Block Handlers](minecraft-integration.md#4-block-handlers).

---

## 2. Ability Registry

### 2.1 Responsibility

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

### 2.2 Ability Configuration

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

---

## 3. Active Abilities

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

### 3.1 Ability Activation Process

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

---

## 4. Active Effects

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

---

## 5. Cooldowns

Cooldown handling follows the same separation principle as active effects.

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

* Is the ability available?
* Trigger the cooldown.

It does not need to know how cooldown state is stored.