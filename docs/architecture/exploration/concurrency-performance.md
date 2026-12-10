# Exploration Concurrency and Performance

> Part of the [Exploration System](index.md). See also:
> [minecraft-integration.md](minecraft-integration.md) and
> [persistence.md](persistence.md).

## 1. Execution Contexts

| Operation                   | Execution context                              | State accessed                         |
|-----------------------------|------------------------------------------------|----------------------------------------|
| Chunk load/unload listeners | Bukkit main thread                             | `StructureCache`                       |
| Player movement detection   | Bukkit main thread                             | `StructureLocationStore`, `StructureDiscoveryService` |
| Discovery event dispatch    | Posting thread, normally Bukkit main thread    | Event consumers                        |
| Discovery database load     | `DatabaseWorker`                               | DAO, prepared cache replacement        |
| Coordinated save/logout     | `DatabaseWorker`                               | cache snapshot, DAO                    |
| Autosave trigger            | Spring scheduler, then coordinated player save | dirty players                          |
| Plugin shutdown save-all    | Spring shutdown thread                         | all cache snapshots, DAO               |

The two caches intentionally use different concurrency strategies.

---

## 2. `StructureCache`: Concurrent Reads, Immutable Geometry

`StructureCacheImpl` uses concurrent maps and immutable per-chunk scan results.
Movement readers perform non-blocking lookups and share the immutable geometry.
Chunk insertion/removal is serialized per world using outer-map `compute`,
including removal of an empty world entry. A concurrent insertion therefore
cannot be lost during last-chunk cleanup.

The cache can be called by independent region threads. Bukkit chunk scanning
still belongs to the chunk's owning region. See the shared
[cache concurrency decisions](../cache-concurrency.md) for the boxing trade-off
and the remaining adapter responsibilities.

---

## 3. `PlayerDiscoveryCache`: Cross-Thread Access

`PlayerDiscoveryCacheImpl` uses nested `ConcurrentHashMap` structures and
concurrent key sets because:

* gameplay adds discoveries on the main thread,
* persistence takes snapshots on the shared database worker,
* prepared login loads may replace player state after asynchronous queries.

`replaceAll(...)` constructs a complete copied state before replacing the
player entry. Callers therefore do not observe a partially populated load.

Discovery additions mutate nested maps inside an outer player `compute`,
serializing them with removal and replacement of that player entry.

Snapshot methods copy all levels into immutable collections. Persistence never
iterates the live mutable sets.

---

## 4. Hot-Path Cost Controls

The movement handler is designed around early exits:

1. ignore movement that did not change a block;
2. perform one packed chunk-key lookup;
3. return an empty set for chunks without supported structures;
4. perform numeric piece checks only in relevant chunks;
5. use set insertion for discovery deduplication;
6. avoid all direct database access.

The expensive Paper call `Chunk.getStructures()` occurs on chunk load rather
than player movement.

---

## 5. Memory Characteristics

Transient memory is approximately proportional to:

```text
loaded relevant chunks
    × structures reported per chunk
    × pieces per structure
```

Player-history memory is approximately proportional to:

```text
loaded players × discoveries per player
```

Chunk unload removes structure geometry. Player logout removes discovery state
after a successful coordinated save. These lifecycle boundaries prevent caches
from retaining every structure or player ever seen by the server.

### Large structures

Villages and Ancient Cities may contain many pieces. Piece-level geometry is a
deliberate correctness/memory trade-off: it prevents surface and empty-space
false positives but retains more small records while their chunks are loaded.

### Duplicate geometry across chunks

The same Paper structure may appear in the scan result of several chunks. The
current implementation favors simple per-chunk ownership and may retain
duplicate `StructureLocation` instances. Canonical structure interning is a
possible optimization, but adds reference-management complexity and should be
driven by profiling rather than introduced preemptively.

---

## 6. Persistence Cost

Discovery writes are append-only and idempotent. A save submits the complete
player snapshot grouped by world and lets the primary key ignore existing rows.

This performs more insert attempts than a dirty-entry-only design, but it avoids
maintaining a second per-discovery dirty set and keeps failure recovery simple.
Because discoveries happen much less frequently than block or combat progress,
the simpler snapshot model is appropriate.

---

## 7. Failure and Race Behavior

### Fast rejoin

Prepared loads are applied only for the current login generation. An old query
may finish, but cannot overwrite the cache of a newer session.

### Autosave during gameplay

Persistence reads an immutable snapshot. A discovery added after that snapshot
is not part of the current save, but increments the aggregate dirty version.
Version-aware `markClean(...)` therefore leaves the player dirty for the next
save instead of losing the update.

### Save failure

The aggregate PlayerData save does not mark the player clean. Logout does not
discard the cache after a failed required save, allowing an autosave retry.

### Process crash

Like other cache-first features, discoveries made since the last successful
autosave may be lost in an abrupt process termination. Avoiding this would
require a direct database write or durable event log on every discovery, adding
latency and complexity to a rare, non-critical gameplay event.

---

## 8. When to Optimize Further

Optimization should be considered if profiling shows one of these symptoms:

* `StructureListener.onChunkLoad()` consumes a meaningful portion of tick time;
* piece records remain after their chunks unload;
* many copies of the same structure geometry dominate plugin heap usage;
* movement containment checks become visible with many concurrent players;
* discovery snapshot saves become large enough to affect autosave duration.

Possible responses, in increasing complexity, are:

1. intern `StructureLocation` per world and structure key;
2. pre-group piece bounds by intersecting chunk;
3. maintain a dirty-only discovery set for persistence;
4. add bounded or reference-counted geometry caches.

The current design intentionally chooses clarity and correctness until
measurements justify one of these changes.

