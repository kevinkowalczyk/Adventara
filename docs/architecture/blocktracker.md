# Blocktracker lifecycle and persistence

The blocktracker remembers which blocks players placed, so that breaking a natural block can be
rewarded and a player-placed one cannot. Its state is kept per chunk in memory and persisted
asynchronously to SQLite. The feature follows the ports-and-adapters layout of the other
migrated features; this page describes its parts, the chunk state machine and the persistence
protocol.

## Responsibilities and packages

| Package / type | Responsibility |
|---|---|
| `blocktracker.domain.BlockPosition` | `WorldId` plus block coordinates. Derives the chunk key and the index inside the chunk, so callers never pass chunk coordinates. The index encoding is part of the stored format. |
| `blocktracker.domain.BlockPlacementStatus` | `PLACED`, `NATURAL` or `UNKNOWN` (see [Classification](#classification)) |
| `blocktracker.domain.TrackedChunk` | The state machine of one chunk: markers, load overlay, generations and revisions. Pure rules, no locks. |
| `blocktracker.application.port.inbound.PlacedBlockQuery` | `statusAt(position)`; used by tree felling |
| `blocktracker.application.port.inbound.PlacedBlockRecorder` | `placed`, `broken` and `moved` (piston rule); used by the place, break and piston listeners |
| `blocktracker.application.port.inbound.ChunkTracking` | `chunkLoaded` / `chunkUnloaded`; used by the chunk listener and `LoadedChunkInitializer` |
| `blocktracker.application.port.outbound.PlacedBlockStore` | Outgoing in-memory markers; implemented by `PlacedBlockCache` |
| `blocktracker.application.port.outbound.PlacedBlockSync` | Outgoing "please load and save" request; implemented by `BlockPersistenceCoordinator` |
| `blocktracker.application.service.PlacedBlockTrackingService` | Implements the three inbound ports over the two outgoing ones |
| `blocktracker.infrastructure.cache.PlacedBlockCache` | Map and 64 lock stripes per world around `TrackedChunk`; keyed by `WorldId` |
| `blocktracker.infrastructure.persistence.BlockPersistenceCoordinator` | Executor, coalescing, retry and shutdown barrier |
| `blocktracker.infrastructure.persistence.PlacedBlockRepositoryJooqImpl` | `placed_blocks` rows addressed by `WorldId`; resolves the database id itself |
| `blocktracker.infrastructure.scheduling.BlockAutosaveTask` | Requests a sync every two minutes |
| `blocktracker.bukkit.LoadedChunkInitializer` | Starts tracking chunks that were already loaded when the plugin was enabled |
| `shared.domain.ChunkKeys`, `shared.infrastructure.persistence.WorldRepository` | Chunk key packing and the `WorldId` ↔ database id mapping, shared with `npc` and `exploration` |

`BlockTrackerBoundaryRulesTest` and `FeatureBoundaryRulesTest` guard the boundary: other features depend only on the inbound
ports and the domain values, platform code does not reach application services or infrastructure,
and the application layer does not touch Bukkit, jOOQ or fastutil.

## Worlds

Everything in memory is keyed by the world's `WorldId`. The database id of a world is resolved by
`PlacedBlockRepositoryJooqImpl` on the blocktracker executor and remembered in a map. A read for a
world without a row returns nothing and creates nothing; the first save creates the row. Worlds
that are loaded after startup are therefore tracked without any registration, and no database
access happens on the server thread.

## Classification

`PlacedBlockQuery.statusAt` and `PlacedBlockRecorder.broken` return a `BlockPlacementStatus`:

| Result    | Meaning                         | Adapter decision                  |
|-----------|---------------------------------|-----------------------------------|
| `PLACED`  | Marker known to exist           | No natural-block reward           |
| `NATURAL` | Marker known to be absent       | Existing reward logic may proceed |
| `UNKNOWN` | Database base still unavailable | No natural-block reward           |

Removing a marker returns the classification before removal and records the removal even for
`UNKNOWN`. The break itself is allowed, but its rewards are skipped rather than issued
speculatively. Tree felling skips unknown blocks.

`PlacedBlockRecorder.moved` implements the piston rule: if the marker of any source block is
unknown, nothing changes and the method returns `false`, so the listener cancels the event and a
later attempt succeeds once the load finished. Otherwise the markers of all placed blocks are
removed first and then set at the shifted positions, so a destination that is also a source stays
marked. Natural blocks are left alone. These decisions deliberately favor preventing farming over
granting rewards during a load or database outage. Rewards are not replayed later.

## Chunk states

`TrackedChunk` holds the markers of one chunk and answers every question about them without
knowing about locks, threads or persistence:

| Load state | Meaning | Absent marker is | Changes |
|---|---|---|---|
| `UNLOADED` | Stored markers not yet requested (new entry, or an invalidated load) | `UNKNOWN`, unless removed locally | Kept as an overlay; removals are tombstones |
| `LOADING` | A load owns the current generation | `UNKNOWN`, unless removed locally | Kept as an overlay |
| `READY` | Markers are complete | `NATURAL` | Applied directly; only these chunks are written |
| `FAILED` | The last load failed | `UNKNOWN`, unless removed locally | Kept for the retry |

Orthogonal to the load state, a chunk is *active* while Minecraft has it loaded and *dirty* while a
revision has not been persisted. An inactive chunk reports `UNKNOWN` until gameplay touches it
again; an inactive, clean chunk is discarded.

Transitions:

- Activating an absent chunk creates an `UNLOADED` entry awaiting its first load.
- `startLoad` makes the entry `LOADING` and assigns a unique generation token. The database result
  is applied only while that token is current.
- `completeLoad` subtracts tombstones from the database base, adds local additions and makes the
  entry `READY` (an empty or missing row is a successful empty result). `failLoad` makes it
  `FAILED` without discarding local changes.
- Deactivating a `LOADING` entry returns it to `UNLOADED` with a new generation, so the outstanding
  result is ignored and a recovery load is started later.
- Newly generated Minecraft chunks start `READY` with a known empty base and never query the database.

During a load, additions live in the block set and removals are stored as tombstones. Adding clears
a tombstone; removing clears a local addition. The last local operation wins, and incomplete
entries are never persisted as complete replacement sets.

## Loading and saving

The application never starts I/O itself. `PlacedBlockTrackingService` activates the chunk in
`PlacedBlockStore` and, when stored markers are still needed or a chunk was unloaded, calls
`PlacedBlockSync.requestSync()`.

```text
gameplay thread                          blocktracker executor
---------------                          ---------------------
placed / broken / statusAt
  store.add / remove / status
  store.activate -> needs load?
    requestSync() ─────────────────────► coalesced pass:
chunkUnloaded                              1. cache.beginPendingLoads()
  store.unload                                → repository.find → completeLoad / failLoad
  requestSync() ─────────────────────►    2. cache.snapshotDirtyChunks(≤128)
                                              → repository.save / delete → acknowledgeSave
                                           3. schedule a retry after 5 s on failure
```

All reads and writes share one executor, including unload saves and autosave. Snapshots are created
inside that executor, so an older capture cannot be submitted behind a newer write by another
thread. Each pass first resolves incomplete entries, then captures complete dirty chunks in batches
of at most 128. Each chunk is attempted once per pass; a failed chunk does not prevent the remaining
chunks from being attempted. Requests arriving before a queued pass starts are coalesced, and at
most one additional regular pass is queued while another is running.

The player-data stores write to the same SQLite file from the database thread. SQLite allows one writer at a
time, so a write of either side may wait for the other one, up to the busy timeout of 5 seconds. A write that
still fails is retried as described below. See [Transactions](playerdata/lifecycle.md#transactions).

Every snapshot contains its chunk generation and current revision. A successful repository
save/delete is followed by cache acknowledgement, which counts only for the same generation. Taking
a snapshot alone never makes a chunk clean. Mutations during a write retain a newer dirty revision
for a later pass. Inactive chunks remain available for a rapid reload until their latest revision is
confirmed, and reloading a retained complete entry reuses the cache directly. An empty snapshot
deletes the stored row.

The two-minute autosave remains a trigger. Failed loads or writes schedule one retry pass after five
seconds. Retry snapshots always use current cache data; old failed snapshots are not replayed over
newer writes. A successful pass cancels an unnecessary scheduled retry.

## Shutdown and limits

The coordinator's Spring destruction callback stops accepting sync requests, freezes gameplay
mutations (further changes throw; late unloads are ignored so they cannot invalidate the final
flush's recovery loads) and invalidates outstanding loads. It cancels delayed retry work,
then submits a final flush behind already queued I/O and waits for it. The final pass resolves
retained overlays and attempts all complete dirty chunks; failures are reported together and the
executor is shut down in any case. Because the coordinator depends on the repository and executor,
this callback runs before those dependencies are destroyed. The worker never waits for a Bukkit
callback, so shutdown does not depend on the blocked main thread.

Permanent database errors are reported and keep unconfirmed changes in memory; shutdown cannot
guarantee durability when the database remains unavailable. There is no durable write-ahead queue
for application changes. An abrupt process termination can lose changes since the last successful
save.

Debug logs report queue wait, load/save/failure counts, snapshot time and total pass time. Batching
bounds copied snapshot memory, not the size of one chunk or the total cache retained during an
outage. Large block sets may still increase partition lock time, and repeated batch selection
traverses the chunk registry. Measure these costs before changing the 64-stripe strategy.

Minecraft initialization and gameplay still obey Bukkit/platform ownership. The tracker does not
make the entire plugin Folia-compatible or make multi-chunk gameplay actions transactional across
regions.

## Stored format

Rows live in `placed_blocks(world_id, chunk_key, blocks)`. `chunk_key` is `ChunkKeys.of(chunkX,
chunkZ)`, the block index is `((y + 64) << 8) | ((z & 15) << 4) | (x & 15)` and `blocks` is the
`BlockSetSerializer` format (a count followed by the indices). Existing data stays readable, so these
encodings must not change; `BlockPositionTest` and `PlacedBlockRepositoryJooqImplTest` pin them.

## Verification

- `TrackedChunkTest` covers every state transition without locks or executors.
- `PlacedBlockCacheTest` covers stripe and map management: load ownership across unload/reload,
  retained overlays, acknowledgement of old generations, concurrent mutations and shutdown freezing.
- `PlacedBlockTrackingServiceTest` runs the real cache with a `RecordingPlacedBlockSync` and
  completes loads itself, so every state of a load is observable deterministically.
- `BlockPersistenceCoordinatorTest` uses a repository mock and a real dedicated executor, with latches
  for controlled I/O races: failed reads/writes, batch continuation, deletion, write ordering,
  retained reload data and shutdown.
- `PlacedBlockRepositoryJooqImplTest` runs against SQLite: world rows, round trips and legacy data.
- Listener tests (`BlockPlaceListenerTest`, `BlockBreakListenerTest`, `PistonMoveListenerTest`) check
  the translation from Bukkit events to positions and port calls.

No Bukkit mocks are needed below the listeners.
