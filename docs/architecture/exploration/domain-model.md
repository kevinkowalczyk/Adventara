# Exploration Domain Model

> Part of the [Exploration System](README.md). See also:
> [minecraft-integration.md](minecraft-integration.md) and
> [persistence.md](persistence.md).

## 1. Model Overview

The domain uses separate representations for a loaded structure and a durable
player discovery.

| Model | Purpose |
|---|---|
| `StructureType` | Small quest-facing vocabulary of supported structures |
| `StructurePieceBounds` | Bukkit-independent axis-aligned bounds of one generated piece |
| `StructureLocation` | Runtime structure identity plus geometry used for containment checks |
| `StructureDiscovery` | Minimal durable identity stored for a player |
| `StructureKeys` | Reversible packing of two structure-origin coordinates into one `long` |

---

## 2. `StructureType`

`StructureType` is the stable vocabulary shared by discovery events,
persistence, and the quest-progress adapter.

It intentionally does not expose Paper's `Structure` constants. This provides
two advantages:

1. multiple Minecraft variants can map to one gameplay concept;
2. the rest of the feature remains independent of Bukkit/Paper.

For example:

```text
VILLAGE_DESERT ─┐
VILLAGE_PLAINS ─┤
VILLAGE_SAVANNA ┼──► StructureType.VILLAGE
VILLAGE_SNOWY  ─┤
VILLAGE_TAIGA  ─┘
```

### Trade-off

The abstraction loses biome-specific information. This is beneficial for the
current quest design, but a future quest such as "discover a snowy village"
would require new domain types or an additional variant property.

---

## 3. Structure Identity

A generated structure is identified by:

```text
(world UUID, structure type, structure key)
```

The `structureKey` contains the minimum X and Z coordinates of the complete
Paper structure bounding box. `StructureKeys` packs both signed 32-bit values
into one 64-bit value:

```text
high 32 bits = origin X
low  32 bits = origin Z
```

The operation is reversible through `StructureKeys.originX(...)` and
`StructureKeys.originZ(...)`, including negative coordinates.

### Why a packed `long`?

Advantages:

* one primitive database column instead of two origin columns,
* compact equality and hashing,
* no string parsing,
* full signed integer range is preserved.

Disadvantages:

* the value is not human-readable in database tools,
* coordinate queries require unpacking,
* the identity assumes that `(minimum X, minimum Z, type, world)` is stable and
  unique for generated structures.

The system never treats the key alone as globally unique. World and type remain
part of the discovery identity.

---

## 4. `StructurePieceBounds`

Large generated structures are composed of many individual pieces. A single
overall bounding box may contain empty space or cover vertical areas in which
the player is not actually inside the structure.

For this reason, exploration stores the bounds of each generated piece:

```text
┌────────────── overall structure area ──────────────┐
│                                                    │
│  ┌── piece A ──┐             ┌── piece B ──┐      │
│  │             │             │             │      │
│  └─────────────┘             └─────────────┘      │
│                                                    │
│       empty space does not count as discovery      │
└────────────────────────────────────────────────────┘
```

`StructurePieceBounds.contains(...)` checks all three axes. This prevents a
player standing on the surface above an underground Ancient City from
discovering it.

Minimum boundaries are inclusive and maximum boundaries are exclusive,
matching Bukkit's bounding-box containment semantics.

The constructor rejects inverted bounds so invalid geometry cannot enter the
runtime model.

### Fallback

If Paper reports no individual pieces, `StructureMapper` uses the complete
structure bounding box as one fallback piece. Detection therefore continues to
work, but may be less precise for that structure.

### Trade-off

Piece-level detection uses more objects and performs more containment checks
than one overall bounding box. In return, it avoids false discoveries, which is
especially important for underground structures. The chunk cache limits these
objects to currently loaded chunks.

---

## 5. Runtime and Persistent Representations

`StructureLocation` contains:

* the structure type,
* the compact structure key,
* immutable piece geometry.

It belongs to the temporary `StructureCache` and is used only while relevant
chunks are loaded.

`StructureDiscovery` contains only:

* the structure type,
* the compact structure key.

It belongs to a player and world supplied by the surrounding cache/database
structure.

```text
StructureLocation                 StructureDiscovery
─────────────────                 ──────────────────
type                              type
structureKey        ───────►      structureKey
piece bounds                      (no geometry)
```

Geometry is deliberately not persisted. Minecraft remains the source of truth
for generated structure shapes, and persisting thousands of piece bounds would
duplicate reconstructable world data.

---

## 6. Immutability

The domain models are Java records. `StructureLocation` additionally copies its
piece list with `List.copyOf(...)`.

This protects cached geometry from caller-owned mutable collections and makes
the same model safe to share among read paths. Cache snapshots use the same
defensive-copy principle.

