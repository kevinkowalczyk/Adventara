# Skills System

The skills system turns gameplay activity and quest rewards into persistent player progression. It owns skill levels, experience curves, configurable ability values, active ability state, and the events used by Minecraft presentation and quest requirements.

The domain is independent of Bukkit. Minecraft-specific listeners and effects live under `skills.bukkit` and consume the domain API.

## Responsibilities

The system owns:

- progression for `MINING`, `WOODCUTTING`, `COMBAT`, and `FARMING`;
- linear or exponential XP requirements;
- level-up and ability-upgrade detection;
- configured passive and active ability values;
- active-effect and cooldown state;
- cached skill persistence through the shared player-data lifecycle.

It does not own:

- reading live Bukkit blocks or entities;
- quest progress;
- Bukkit attributes, drops, particles, or boss bars;
- player login/logout scheduling.

## Package map

```text
skills/
├── domain/
│   ├── model/          Skill state and immutable snapshots
│   ├── progression/    XP calculation and experience curves
│   └── ability/        Definitions, registry, rolls, activation, cooldowns
├── application/
│   ├── port/           Neutral reward and passive effect contracts
│   ├── passive/        Desired-state selection and per-effect outcomes
│   └── reward/         Pure vanilla XP definitions and fallback rules
└── infrastructure/
    ├── listener/       EventBus adapters
    ├── cache/          Runtime player skills
    └── database/       Synchronous and asynchronous DAO APIs

skills/bukkit/
├── adapter/reward/     Platform bindings for neutral reward ports
├── adapter/passive/    Player-scheduled attribute application
├── passive/            Bukkit attribute effects
├── progressbar/        XP feedback
└── registries/         Block, mining, woodcutting, and combat behavior
```

## Main progression flow

```text
Bukkit gameplay event
        │
        ▼
captured BlockSource / EnemyKey
        │
        ▼
GameplayProgressService
    ├─ independent quest target -> quest event
    └─ skill reward resolver
        │
        ▼
SkillProgressionService.addExperience
    ├─ resolve XP multiplier
    ├─ create or obtain Skill
    ├─ mutate level and XP atomically
    ├─ mark PlayerData dirty
    ├─ publish ExperienceGainEvent
    └─ publish level/ability events when applicable
```

## Design decisions

### Mutable gameplay aggregate, immutable persistence snapshot

`Skill` is a small mutable domain entity optimized for frequent XP additions. Persistence receives `SkillSnapshot` values created under the same synchronization boundary as mutation.

This avoids replacing cache entries for every block or kill while still giving asynchronous persistence a coherent level/XP pair. The trade-off is that every mutation path must continue using the entity's synchronization contract.

### Sparse ability configuration

Ability values are configured only at levels where they change. The registry resolves the greatest configured level less than or equal to the player's level.

This keeps YAML concise, but every ability needs a level-one baseline so lookups have a defined value from the start.

### Shared gameplay events

Skills and quest progress independently consume normalized block and entity events. Neither feature calls the other. This prevents progression mechanics from coupling quest logic to the skill model.

## Documentation map

- [Progression domain](backend.md)
- [Ability system](abilities.md)
- [Passive effect selection and application](passive-effects.md)
- [Events and cross-feature integration](events.md)
- [Persistence and player-data lifecycle](persistence.md)
- [Concurrency and runtime state](concurrency.md)
- [Minecraft integration](minecraft-integration.md)
