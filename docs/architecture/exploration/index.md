# Exploration System

## 1. Responsibility

The Exploration System detects when a player enters a supported generated
Minecraft structure for the first time.

It is responsible for:

* discovering supported structures in loaded chunks,
* determining whether a player is physically inside a structure piece,
* assigning a stable identity to each generated structure,
* remembering discoveries per player and world,
* publishing one `StructureDiscoveredEvent` per new discovery,
* persisting discoveries through the shared PlayerData lifecycle.

It is deliberately **not** responsible for deciding whether a player currently
has an exploration quest. A discovery is a permanent player fact. Quest
progress is an independent consumer of the discovery event.

---

## 2. Architecture Overview

The feature is split into four cooperating areas:

```text
┌───────────────────────────────────────────────────────────┐
│                    Paper integration                      │
│                                                           │
│  ChunkLoadEvent ──► StructureMapper ──► LoadedStructureIndex │
│  ChunkUnloadEvent ───────────────────► index cleanup      │
│  PlayerMoveEvent ──► StructureDiscoveryRecorder           │
└─────────────────────────────┬─────────────────────────────┘
                              │ StructureLocation
                              ▼
┌───────────────────────────────────────────────────────────┐
│                    Discovery runtime                      │
│                                                           │
│  StructureDiscoveryService ──► DiscoveryStore             │
│          │                                                │
│          ├── mark the player dirty via the store          │
│          └── publish StructureDiscoveredEvent             │
└──────────────────────┬───────────────────┬────────────────┘
                       │                   │
                       ▼                   ▼
              Quest Progress       PlayerData Persistence
                       │                   │
                       ▼                   ▼
             StructureType       jOOQ / SQLite
```

The Paper layer is the only part that handles `Chunk`, `Location`,
`GeneratedStructure`, or Bukkit bounding boxes. The domain models and discovery
service remain usable without a running Minecraft server.

---

## 3. Two Different Caches

Exploration uses two caches because they solve different problems and have
different lifetimes.

| Cache | Contents | Lifetime | Persistent |
|---|---|---|---|
| `StructureCache` (`StructureLocationStore`) | Geometry of supported structures in currently loaded chunks | Chunk load to chunk unload | No |
| `PlayerDiscoveryCache` (`DiscoveryStore`) | Structures already discovered by loaded players | Player login to logout | Yes |

Keeping these responsibilities separate is important:

* structure geometry can always be reconstructed from Paper and should not be
  stored in the database;
* player discoveries are durable game progress and must survive restarts;
* unloading a chunk must not make a player forget a discovery;
* logging out a player must not retain their discovery set indefinitely in
  memory.

See [minecraft-integration.md](minecraft-integration.md) for the structure
cache and [persistence.md](persistence.md) for the player cache.

---

## 4. Architectural Boundaries

| Boundary                     | Data crossing the boundary                         | Direction               |
|------------------------------|----------------------------------------------------|-------------------------|
| Paper → Exploration domain   | `GeneratedStructure` mapped to `StructureLocation` | Inbound                 |
| Exploration → Quest Progress | `StructureDiscoveredEvent`                         | Outbound                |
| Exploration → PlayerData     | dirty marker and prepared persistence load         | Bidirectional lifecycle |
| Exploration → Database       | `StructureDiscovery` snapshots                     | Outbound                |

The key rule is:

> Minecraft structure objects and bounding boxes never enter persistence or
> quest progress. They are converted into immutable Exploration models first.

This keeps quest progress independent of Paper and prevents database code from
depending on loaded worlds or chunks.

---

## 5. Supported Structures

The current domain supports:

* `ANCIENT_CITY`,
* `VILLAGE`.

All five Minecraft village variants map to the single domain type `VILLAGE`.
This is intentional: quests describe the gameplay concept "discover a
village", not the implementation detail of its biome-specific structure key.

Unsupported Paper structures are ignored by `StructureMapper` and therefore
do not consume runtime cache space or produce discovery events.

---

## 6. Documentation Map

* [domain-model.md](domain-model.md) — structure identity, compact keys,
  piece-level geometry, and discovery identity
* [minecraft-integration.md](minecraft-integration.md) — chunk scanning,
  movement handling, mapping, and cache lifetime
* [discovery-flow.md](discovery-flow.md) — deduplication, dirty tracking,
  events, and quest progress integration
* [persistence.md](persistence.md) — schema, DAO behavior, PlayerData lifecycle,
  autosave, logout, and shutdown
* [concurrency-performance.md](concurrency-performance.md) — execution
  contexts, thread-safety choices, performance characteristics, and trade-offs

---

## 7. Complete Runtime Flow

```text
Chunk loads
    │
    ▼
Paper returns generated structures
    │
    ▼
Supported structures are mapped and cached for the chunk
    │
    ▼
Player changes block position
    │
    ▼
Cached structures for destination chunk are checked
    │
    ▼
Player is inside at least one exact structure piece?
    │
    ├── No ──► stop
    │
    └── Yes
          │
          ▼
    Add discovery to player cache
          │
          ├── Already present ──► stop
          │
          └── New
                │
                ├── mark PlayerData dirty
                └── publish StructureDiscoveredEvent
                            │
                            ▼
                   matching active quest progress
```

The database is not accessed in this gameplay path. Durability is handled
later by autosave, logout, or plugin shutdown.

