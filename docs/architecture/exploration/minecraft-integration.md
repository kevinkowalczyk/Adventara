# Exploration Minecraft Integration

> Part of the [Exploration System](index.md). See also:
> [domain-model.md](domain-model.md) and
> [discovery-flow.md](discovery-flow.md).

## 1. Responsibility

The `exploration.bukkit` package adapts Paper APIs to the framework-independent
Exploration model.

| Component | Responsibility |
|---|---|
| `StructureListener` | Scans a chunk when it loads and reports the result to `LoadedStructureIndex`; reports unloads |
| `StructureMapper` | Converts supported Paper structures and bounding boxes into domain models |
| `PlayerMoveListener` | Passes block-changing movement (world, chunk, position) to `StructureDiscoveryRecorder` |
| `StructureCache` | Infrastructure implementation of `StructureLocationStore` for loaded chunks |

No database access occurs in these listeners.

---

## 2. Chunk Load Flow

```text
ChunkLoadEvent
      │
      ▼
chunk.getStructures()
      │
      ▼
StructureMapper.map(...)
      │
      ├── unsupported structure ──► ignored
      │
      └── supported structure
              │
              ▼
       StructureLocation
              │
              ▼
LoadedStructureIndex.chunkLoaded(world, chunkX, chunkZ, set)
      └── StructureLocationStore.putStructures(...)
```

The complete scan result is cached, including an empty set. Remembering empty
results distinguishes an already scanned chunk from an unknown chunk and avoids
repeated structure queries while the chunk remains loaded.

### Why scan on `ChunkLoadEvent`?

The alternative would be calling Paper's structure APIs from every movement
event. Chunk-load scanning moves the comparatively expensive lookup to a much
less frequent lifecycle event. Player movement then performs only in-memory
lookups and numeric bounds checks.

Advantages:

* no world-generation structure lookup on every movement,
* predictable movement-handler cost,
* empty chunks are cheap after their initial scan.

Disadvantages:

* loaded chunks retain mapped piece geometry,
* a large structure may be returned for multiple chunks and therefore be
  materialized more than once,
* chunk loading performs additional work even if no player currently has an
  exploration quest.

The last point is intentional because discoveries are player history, not
temporary quest state.

---

## 3. Structure Mapping

`StructureMapper` performs three translations:

1. Paper `Structure` → `StructureType`,
2. complete bounding-box minimum X/Z → compact `structureKey`,
3. Paper piece bounding boxes → immutable `StructurePieceBounds`.

Unsupported structures return `Optional.empty()`.

The mapper is the only class that understands Paper structure variants. The
domain and database therefore do not need to change when a Paper constant is
renamed or several constants represent the same gameplay concept, provided the
mapper is updated.

---

## 4. Movement Detection

`PlayerMoveListener` first checks `PlayerMoveEvent.hasChangedBlock()`.
Rotation and sub-block movement are ignored.

For a changed block position, the listener resolves the destination chunk, world UUID and
coordinates and calls `StructureDiscoveryRecorder.recordPosition`. The use case:

1. reads the structures indexed for that chunk,
2. tests the destination against every structure's individual pieces,
3. discovers each matching structure.

```text
PlayerMoveEvent
      │
      ├── same block ──► stop
      │
      ▼
destination chunk lookup
      │
      ├── no cached structures ──► stop
      │
      ▼
piece containment checks
      │
      ├── outside every piece ──► stop
      │
      ▼
StructureDiscoveryService discovery
```

### Why block changes instead of chunk changes?

A chunk-change-only listener would miss a player entering a structure piece
while remaining inside the same chunk. This is common for large buildings and
underground structures. Block-level changes provide correct entry detection,
while the early return still removes the majority of raw movement events.

### Why check Y coordinates?

Horizontal chunk membership is not proof that the player entered a structure.
An underground structure can be loaded while the player is on the surface.
Three-dimensional piece checks prevent this false positive.

---

## 5. `StructureCache`

Conceptually, the cache stores:

```text
World UUID
    │
    └── packed chunk key
            │
            └── Set<StructureLocation>
```

Chunk coordinates are packed into a primitive `long` using the shared
`ChunkKeys` utility. fastutil's `Long2ObjectOpenHashMap` avoids boxing every
chunk key as a `Long`.

The cache makes defensive copies of stored sets and returns immutable empty
sets for unknown chunks.

### Lifetime

* `ChunkLoadEvent` inserts or replaces a chunk result.
* `ChunkUnloadEvent` removes the chunk result.
* an empty per-world map is removed after its last chunk unloads.
* `removeWorld(...)` supports complete world cleanup.

The cache is intentionally not persisted: its contents describe currently
loaded Minecraft state and can be reconstructed.

---

## 6. Current Limitation: Repeated Structure Materialization

Paper may expose the same generated structure from multiple intersecting
chunks. The current cache stores a separately mapped `StructureLocation` in
each chunk result. This favors simple ownership and cleanup over maximum memory
deduplication.

A future optimization could intern structures per `(world, type,
structureKey)` and let chunks reference the canonical instance. That would
reduce repeated piece lists, but requires reference counting or another safe
cleanup policy. It should only be introduced if profiling shows a material
memory cost.

