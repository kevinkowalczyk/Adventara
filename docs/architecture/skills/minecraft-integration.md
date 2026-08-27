# Minecraft Integration/Presentation

> Part of the [Skill Progress System](README.md). See also: [backend.md](backend.md), [abilities.md](abilities.md), [events.md](events.md).

## 1. Responsibility

The Minecraft layer translates Bukkit events and Minecraft objects into framework-independent core events.

It is responsible for:

* listening to Bukkit events,
* resolving Minecraft blocks/entities,
* mapping them to skill-related information,
* invoking concrete Minecraft handlers,
* publishing core events.

The backend system never receives `Block`, `Player`, `Material` or other Bukkit objects.

---

## 2. Block Break Flow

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

---

## 3. `BlockMapper`

### 3.1 Responsibility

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

---

## 4. Block Handlers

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

The handler can therefore apply skill-specific Minecraft behavior (e.g. `rollDoubleDrop(...)`, `fellWholeTree(...)` 
from [abilities.md § Ability System](abilities.md#1-ability-system)) before the generic `BlockBrokenEvent` is published.

---

## 5. Publishing `BlockBrokenEvent`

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

This keeps the systems decoupled. See [events.md § Skill/Quest Decoupling](events.md#3-skillquest-decoupling) for how 
this boundary is consumed on the Skill side, and the [Progress System's events documentation](../progress/events.md) for
how it is consumed on the Quest side.