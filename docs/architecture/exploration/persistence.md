# Exploration Persistence

> Part of the [Exploration System](index.md). See also:
> [discovery-flow.md](discovery-flow.md) and
> [concurrency-performance.md](concurrency-performance.md).

## 1. Responsibility

Exploration persistence stores the identities of structures already discovered
by each player. It does not store Minecraft structure geometry or loaded-chunk
state.

The persistence path consists of:

| Component                           | Responsibility                                           |
|-------------------------------------|----------------------------------------------------------|
| `PlayerDiscoveryCache`              | Runtime player discovery state                           |
| `PlayerDiscoveryPersistenceService` | Load, snapshot save, save-all, and unload coordination   |
| `ExplorationDao`                    | Synchronous discovery database operations                |
| `ExplorationDaoJooqImpl`            | jOOQ/SQLite implementation                               |
| `PlayerDataPersistenceService`      | Coordinates Exploration with all other player-data areas |

---

## 2. Database Schema

Migration `V8__exploration.sql` creates
`player_discovered_structures`:

| Column           | Meaning                                       |
|------------------|-----------------------------------------------|
| `player_id`      | Internal foreign key into `players`           |
| `world_id`       | Internal foreign key into `worlds`            |
| `structure_type` | Name of the domain `StructureType`            |
| `origin_key`     | Packed X/Z structure origin                   |
| `discovered_at`  | SQLite `CURRENT_TIMESTAMP` at first insertion |

The composite primary key is:

```text
(player_id, world_id, structure_type, origin_key)
```

This directly enforces the domain's discovery identity and makes repeated
snapshot saves idempotent.

Both foreign keys use `ON DELETE CASCADE`. Removing a player or world therefore
removes dependent discovery rows without manual cleanup across tables.

`discovered_at` is currently informational and not read by the application.
SQLite's `CURRENT_TIMESTAMP` is UTC.

---

## 3. Internal Numeric Keys

Runtime APIs use public UUIDs for players and `WorldId` for worlds. The database uses compact
numeric foreign keys.

`ExplorationDaoJooqImpl` delegates translation to:

* `PlayerRepository`,
* `WorldRepository`.

Writes use `getOrCreate(...)`; reads use `findId(...)` and return empty results
when the player or world is unknown.

### Why reads do not create identities

A query should not mutate the database. Keeping lookup and creation separate:

* avoids orphan player/world rows caused by reads,
* makes empty results predictable,
* keeps side effects restricted to actual writes.

---

## 4. Write Semantics

`insert(...)` stores one discovery. `insertAll(...)` builds a jOOQ batch for one
player/world snapshot.

Both use `ON CONFLICT DO NOTHING`.

This is necessary because the in-memory cache represents the complete known
set, while autosave and logout may submit structures that were already saved.
The database primary key turns repeated writes into harmless no-ops.

An empty bulk snapshot returns before creating player or world rows.

### Trade-off: append-only persistence

Normal saving inserts discoveries but does not delete rows absent from the
snapshot. This matches the domain rule that discoveries are permanent.

Advantages:

* safe repeated snapshots,
* no accidental history loss,
* no diff calculation required.

Disadvantage:

* removing or redefining a structure type requires an explicit migration or
  maintenance policy.

---

## 5. Player Load

`prepareLoad(player)` runs the DAO query on the shared `DatabaseWorker` and returns a
deferred `PreparedPlayerDataLoad`:

```text
DatabaseWorker
      │
      ▼
ExplorationDao.getAll(player)
      │
      ▼
PlayerDiscoveries (grouped by `WorldId`)
      │
      ▼
PreparedPlayerDataLoad
      │
      ▼ only if login generation is still current
PlayerDiscoveryCache.replaceAll(PlayerDiscoveries)
```

The database query and cache mutation are intentionally separated.
`PlayerLoadCoordinator` may reject a prepared result from an obsolete login,
for example when a player joins, leaves, and rejoins before the first query
finishes.

`replaceAll(PlayerDiscoveries)` is authoritative rather than additive. It removes stale
in-memory discoveries and installs defensive concurrent copies of the loaded
state.

Loading does not mark PlayerData dirty because it restores persisted state; it
does not represent a new gameplay change.

---

## 6. Autosave and Logout

A new discovery marks the aggregate `PlayerDataCache` dirty.

The shared PlayerData autosave runs every five minutes and schedules saves only
for dirty players. During a successful save:

```text
PlayerDataPersistenceService
      │
      ▼
PlayerDiscoveryPersistenceService.savePlayer(player)
      │
      ▼ immutable cache snapshot
one DatabaseTransactions transaction
      │
      ▼
ExplorationDao.insertAll(...) per world
```

All worlds of one player are written in one transaction. If one world fails, the discoveries written for the
other worlds by this save are rolled back too, and the player stays dirty. Other players are saved in their own
transactions.

The player is marked clean only after all player-data persistence areas have
succeeded. If Exploration saving throws, the aggregate save fails and the
player remains dirty for a later retry.

On logout, the coordinated lifecycle saves dirty data before unloading the
player cache. If the player rejoins while the asynchronous logout is in
progress, generation checks prevent the old logout from removing the new
session's cache.

---

## 7. Plugin Shutdown

`PluginShutdown` calls `saveAll()` on every `PlayerDataPart`, including `PlayerDiscoveryPersistenceService`.

`saveAll()`:

1. takes a deep immutable snapshot of all cached players;
2. attempts to save each player independently;
3. continues after individual failures;
4. throws one aggregate exception with suppressed causes after all attempts.

This failure isolation prevents one broken player record from blocking every
other player's discovery save.

---

## 8. Cache Snapshot Design

`PlayerDiscoveryCache` is conceptually:

```text
Player UUID
    │
    └── WorldId
            │
            └── Set<StructureDiscovery>
```

Read methods return deep immutable snapshots. The outer player map, world maps,
and discovery sets cannot be mutated by DAO or lifecycle callers.

This costs allocation during persistence, but provides a stable view while
gameplay may continue adding discoveries. The expected discovery volume is low
enough that correctness is preferred over exposing live concurrent collections.

