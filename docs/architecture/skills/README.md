# Skill Progress System

## 1. Responsibility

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

---

## 2. Architecture Overview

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

The Minecraft layer is therefore a presentation/integration layer around the core system rather than part of the skill domain itself.

See [backend.md](backend.md) and [abilities.md](abilities.md) for the full core-layer breakdown, [minecraft-integration.md](minecraft-integration.md) for the Minecraft layer, and [persistence.md](persistence.md) for the persistence layer.

---

## 3. Architectural Boundaries

The following boundaries define what crosses into and out of the Skill Progress System.

| Boundary           | What crosses it                                                                                                                                                       | Direction       |
|--------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------|-----------------|
| Minecraft → Core   | `BlockBrokenEvent`, `EntityKillEvent` (core events, framework-independent)                                                                                            | Inbound         |
| Core → Persistence | Skill load/save via `SkillCache` → DAO → JOOQ → SQLite                                                                                                                | Outbound        |
| Core → Consumers   | `ExperienceGainEvent`, `LevelUpEvent`                                                                                                                                 | Outbound        |
| Skill ↔ Quest      | Both systems consume the same core gameplay events (`BlockBrokenEvent`, `EntityKillEvent`) independently, via the shared `EventBus`; neither calls the other directly | Shared boundary |

The key architectural rule is:

> The core skill system (`SkillProgressionService`, `Skill`, `ExperienceCurve`, the Ability System) never receives 
> Bukkit types (`Block`, `Player`, `Material`, ...). All Minecraft-specific data is resolved and mapped to domain 
> concepts before it reaches the core layer.

This mirrors the Progress System's own boundary with the same shared gameplay events — see the 
[Progress System's events documentation](../progress/events.md) for how `BlockBrokenEvent`/`EntityKillEvent` are 
consumed on that side.

---

## 4. Documentation

This documentation set is split into the following documents:

* [backend.md](backend.md) — `SkillProgressionService`, the `Skill` domain entity, and `ExperienceCurve` implementations
* [abilities.md](abilities.md) — Ability System, Ability Registry, active abilities, active effects, and cooldowns
* [minecraft-integration.md](minecraft-integration.md) — Minecraft layer, block-break flow, `BlockMapper`, block handlers
* [persistence.md](persistence.md) — `SkillCache` and the persistence layer
* [events.md](events.md) — consumed/published core events and the Skill/Quest decoupling boundary
* [concurrency.md](concurrency.md) — execution contexts, confirmed cross-thread races, and recommended fixes

---

## 5. Overall Architecture Summary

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

This separation keeps the core progression rules independent of Minecraft, allows Skill and Quest to evolve 
independently, and makes the system easier to test and extend.