# Blocktracker lifecycle and persistence

The Bukkit service translates world UUIDs and coordinates. `PlacedBlockCache`
owns chunk state, load generations, local changes and persistence revisions.
`BlockPersistenceCoordinator` lives in infrastructure and performs all database
reads/writes and snapshot capture on `blockTrackerExecutor`.

## Loading and gameplay

Activating an absent chunk creates an `UNLOADED` entry awaiting its first load.
A persistence pass atomically reserves `UNLOADED` or `FAILED` entries as `LOADING`, assigning
unique generation tokens. The database result is applied only if the token is
still current. Failure restores `FAILED` without discarding local changes.
Missing database rows are successful empty results, so empty chunks become
`READY` and do not cause repeated queries. Newly generated Minecraft chunks
start with a known empty base and bypass the database query.

During a load, additions live in the entry's block set and removals are stored as
tombstones. Adding clears a tombstone; removing clears a local addition. Load
completion subtracts tombstones from the database base and applies additions
under the same partition lock. The last local operation wins. Incomplete entries
are never persisted as complete replacement sets.

`BlockPlacementStatus` has three values:

| Result    | Meaning                         | Adapter decision                  |
|-----------|---------------------------------|-----------------------------------|
| `PLACED`  | Marker known to exist           | No natural-block reward           |
| `NATURAL` | Marker known to be absent       | Existing reward logic may proceed |
| `UNKNOWN` | Database base still unavailable | No natural-block reward           |

Removing a marker returns the classification before removal and records the
removal even for `UNKNOWN`. The break itself is allowed, but its rewards are
skipped rather than issued speculatively. Tree felling skips unknown blocks.
Piston movement is cancelled if any source marker is unknown, before applying
any marker movements; a later event may proceed once the load finishes. These
decisions deliberately favor preventing farming over granting rewards during a
load or database outage. Rewards are not replayed later.

## Unload, reload and saving

Unload marks an entry inactive and invalidates its pending load generation.
Clean entries can be evicted immediately. Dirty entries stay in memory until
persistence confirms their current revision. An incomplete dirty entry receives
a fresh recovery load; recovery does not reactivate the Minecraft chunk.
Reloading a retained complete entry reuses the latest cache data directly.

All reads and writes share one executor, including unload saves and autosave.
Snapshots are created inside that executor, so an older capture cannot be
submitted behind a newer write by another thread. Each pass first resolves
incomplete entries, then captures complete dirty chunks in batches of at most
128. Each chunk is attempted once per pass; a failed chunk does not prevent the
remaining chunks from being attempted. Requests arriving before a queued pass
starts are coalesced, and at most one additional regular pass is queued while
another is running.

Every snapshot contains its chunk generation and current revision. A successful
repository save/delete is followed by cache acknowledgement. Taking a snapshot
alone never makes a chunk clean. Mutations during a write retain a newer dirty
revision for a later pass. Inactive chunks remain available for a rapid reload
until their latest revision is confirmed. An empty snapshot means deletion of
the old database row.

The existing two-minute autosave remains a trigger. Load/unload requests may
also save complete dirty data earlier. Failed loads or writes schedule one retry
pass after five seconds. Retry snapshots always use current cache data; old
failed snapshots are not replayed over newer writes. A successful pass cancels
an unnecessary scheduled retry. Blocking saves report aggregated failures.

## Shutdown and limits

The coordinator's Spring destruction callback stops accepting requests, freezes
gameplay mutations and invalidates outstanding loads. It cancels delayed retry
work, then submits a final flush behind already queued I/O and waits for it.
The final pass resolves retained overlays and attempts all complete dirty chunks.
Because the coordinator depends on the repository and executor, this callback
runs before those dependencies are destroyed. The worker never waits for a
Bukkit callback, so shutdown does not depend on the blocked main thread.

Permanent database errors are reported and keep unconfirmed changes in memory;
shutdown cannot guarantee durability when the database remains unavailable.
There is no durable write-ahead queue for application changes. An abrupt process
termination can lose changes since the last successful save.

Debug logs report queue wait, load/save/failure counts, snapshot time and total
pass time. Batching bounds copied snapshot memory, not the size of one chunk or
the total cache retained during an outage. Large block sets may still increase
partition lock time, and repeated batch selection traverses the chunk registry.
Measure these costs before changing the 64-partition strategy.

Minecraft initialization and gameplay still obey Bukkit/platform ownership.
This change does not make the entire plugin Folia-compatible or make multi-chunk
gameplay actions transactional across regions.

## Verification

Cache tests cover load ownership, empty loads, overlays, concurrent mutations,
revision acknowledgement, unload/reload and shutdown freezing. Coordinator tests
use repository mocks and a real dedicated executor, with latches for controlled
I/O races. They cover failed reads/writes, batch continuation, deletion, write
ordering, retained reload data and shutdown. No Bukkit mocks are needed.
