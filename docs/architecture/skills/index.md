# Skills System

The skills system turns gameplay activity and quest rewards into persistent player progression. It owns skill levels, experience curves, configurable ability values, active ability state, and the events used by Minecraft presentation and quest requirements.

The domain and application layers are independent of Bukkit. Minecraft-specific listeners and effects live under `skills.bukkit` and consume the inbound ports. `SkillBoundaryRulesTest` and `FeatureBoundaryRulesTest` guard this boundary.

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
│   ├── model/          Skill state, snapshots, XP sources
│   ├── experience/     Stored XP units
│   ├── progression/    Experience curves
│   ├── events/         Published skill signals
│   ├── reward/         Vanilla XP tables and fallback rules
│   └── ability/        Definitions, upgrade policy, activatable abilities
├── application/
│   ├── model/          SkillProgress, ActivationOutcome, passive effect results
│   ├── port/inbound/   Use-case and query contracts per caller role
│   ├── port/           SkillStore, AbilityCooldownStore, ActiveAbilityEffectStore, PassiveEffectPort
│   └── service/        Progression, queries, activation, passive effects, rewards
└── infrastructure/
    ├── cache/          SkillCache implements SkillStore (+ persistence, legacy exception)
    ├── database/       SkillsDao
    ├── ability/        In-memory cooldown and active-effect stores
    ├── definition/     Ability and experience-curve config loaders
    └── listener/       Passive-effect and state-cleanup event adapters

skills/bukkit/
├── adapter/passive/    Player-scheduled attribute application
├── commands/           /skills, /ability and /adventara admin skill
├── menu/               Kit overview/detail + Bukkit-free card models
├── passive/            Bukkit attribute effects
├── progressbar/        XP feedback
└── registries/         Block, mining, woodcutting, and combat behavior
```

### Ports by caller

| Port | Used by |
|---|---|
| `SkillExperienceRecorder` | gameplay, quest rewards |
| `SkillAdministration` | `/skill` command |
| `SkillLevelQuery` | achievements (0 when the skill is not cached) |
| `SkillSnapshotQuery` | quest requirements, dialogue conditions, quest journal |
| `SkillProgressQuery` | skill menu, `/adventara admin skill <player>` |
| `AbilityCatalogQuery`, `AbilityCheckQuery` | skill menu, block/combat handlers |
| `AbilityActivationUseCase` | `/ability <ability>`, skill detail Shift + Left-click |
| `AbilityCooldownQuery` | remaining cooldown in skill detail |
| `SkillMilestoneQuery` | merged configured thresholds for cards and level road |
| `SkillRewardCatalogQuery` | best vanilla XP sources in the skill overview, scaled by the XP multiplier of the player's level (`AbilityDefinitionIndex.xpMultiplier`, shared with XP gains) |
| `AbilityStateRetention` | `AbilityStateCleanupListener` |
| `PassiveAbilityUseCase` | `PassiveAbilityListener` |
| `BlockSkillRewardQuery`, `EnemySkillRewardQuery` | `SkillActionExperienceAdapter`, block listeners |

No port returns a live `Skill`; other features receive `SkillSnapshot` or `SkillProgress`.

## Main progression flow

```text
Bukkit gameplay event
        │
        ▼
captured BlockSource / EnemyKey
        │
        ▼
GameplayProgressService
    ├─ BlockBrokenEvent / EntityKillEvent -> quests, achievements
    └─ ActionExperiencePort (SkillActionExperienceAdapter)
        │
        ▼
BlockSkillRewardQuery / EnemySkillRewardQuery
        │
        ▼
SkillExperienceRecorder.addExperience
    (SkillProgressionService)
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

Ability values are configured only at levels where they change. The ability definition index resolves the greatest configured level less than or equal to the player's level.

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
- [Skill menu verification](menu-verification.md)
