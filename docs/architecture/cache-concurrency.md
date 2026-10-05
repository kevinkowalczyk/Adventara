# Cache Concurrency

Caches may be called from independent Folia regions and persistence executors.
Collection safety belongs to the cache; Bukkit scheduling, login generations and
whole gameplay transactions belong to their callers.

## Storage decisions

| Cache                 | Storage and synchronization                                                                       | Returned data                                                               |
|-----------------------|---------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------|
| Placed blocks         | Concurrent world registry, 64 locked primitive partitions; chunk state and revisions share a lock | Immutable copies of block sets                                              |
| Structures            | Nested concurrent maps, immutable scan results; world mutations use `compute`                     | Shared immutable geometry                                                   |
| Player discoveries    | Concurrent player/world maps and sets; player mutations use `compute`                             | Immutable copies at every collection level                                  |
| Quest status          | Concurrent player/quest maps; player mutations use `compute`                                      | Immutable maps of enum values                                               |
| Quest progress        | Concurrent player/quest maps; synchronized progress objects                                       | Immutable map structure; use `QuestProgress.snapshot()` for value snapshots |
| Skills                | Concurrent player/skill maps; synchronized skill reads and writes                                 | Immutable map structure; use `Skill.snapshot()` for value snapshots         |
| Campaigns             | Concurrent player registry with statuses and tracked selection in one player entry                | Immutable status maps                                                       |
| Achievements          | Player registry with 64 coordination monitors; atomic first unlocks                               | Immutable unlock/counter snapshots                                          |
| Player dirty versions | Concurrent map, monotonic version allocation and conditional removal                              | Copied player IDs                                                           |

## Placed blocks

A mixed packed chunk key selects one of 64 partitions. Each partition owns a
primitive map of chunk entries. All access to entries and their block sets
happens while holding that partition's monitor. Block indexes and chunk keys
remain primitive on the normal placement, break and lookup paths.

This avoids a shared lock for every chunk in a world and nested locks for the
map and each block set. Chunks assigned to the same partition still contend;
64 is an initial bounded-memory trade-off, not a measured optimum. A busy single
chunk must serialize mutations regardless of partition count.

Each chunk entry has a load state (`UNLOADED`, `LOADING`, `READY`, `FAILED`), a unique
load generation, local additions/removals and current/persisted revisions.
A successful empty database result is also `READY`. While loading, the last
local operation for a block overrides the database base; removals are retained
as tombstones. Queries distinguish `PLACED`, `NATURAL` and `UNKNOWN`.

Unload invalidates pending load ownership and deactivates the entry. Clean
entries are removed immediately. Unconfirmed changes stay owned by the cache;
a later reload reuses them, or an internal recovery load finishes the overlay
without reactivating the Minecraft chunk. Old callbacks cannot repopulate an
unloaded chunk or clear a newer load's state.

`snapshotDirtyChunks(limit, attemptedChunks)` captures only complete dirty
entries, with immutable copied block sets and their generation/revision. It does
not clear dirty state. `acknowledgeSave(snapshot)` advances the persisted revision
only for that generation, leaving newer changes dirty. Empty snapshots delete
old database rows. An inactive entry is discarded only after successful saving.
The separate dirty-draining and unconditional chunk-removal APIs were removed.

Partition locks cover cache changes and copying, never database I/O. Snapshots
are taken on the dedicated blocktracker I/O executor in batches of at most 128
chunks. Large individual block sets can still extend a partition's lock time;
partition count and representation should be tuned using measurements.
World partition metadata remains allocated for worlds touched during this plugin
lifetime.

See [Blocktracker lifecycle and persistence](./blocktracker.md) for write ordering,
retry behavior, adapter decisions and shutdown guarantees.

## Structures

Player movement needs frequent reads, whereas a chunk's geometry changes only
when it is scanned or removed. `Set.copyOf` publishes one immutable result;
`StructureLocation` also copies its piece list, and piece bounds are records.
Readers share that geometry safely without copying it or acquiring a world lock.

`ConcurrentHashMap.get` performs non-blocking retrievals. Updates and last-chunk
removal use `compute` on the outer world entry, so empty-world cleanup cannot
remove a concurrent insertion or let an insertion mutate an already detached
world map. This serializes the short cache mutations per world; scanning Minecraft
structures and copying the input set happen before entering that operation.

The inner map boxes packed chunk keys as `Long`. This trades some allocation and
entry memory for standard concurrent reads. A primitive synchronized map would
save that boxing but serialize movement readers through the same world monitor.
A copy-on-write world map would copy all chunk entries for every scan/unload.

## Player caches

Mutation of a nested player map happens inside an outer `compute` operation.
Removal and replacement of that player entry therefore cannot detach the map
between its lookup and the write. Single-entry readers remain ordinary concurrent
lookups. Campaign status and tracked selection share one entry so player removal
cannot erase a selection written into a newer entry.

Snapshots copy collection structure; they are not a global transaction across
players, worlds or mutable model values. Skill and progress persistence must
continue taking synchronized value snapshots. Read-modify-reward sequences in
services require their own atomicity; concurrent collections alone do not ensure
that a quest completion reward is issued only once.

Saving one player's skills uses `getSkills(player)`, avoiding a full-server cache
snapshot per player and repeated copying during autosave.

## Dependency choice and performance limits

The [Trivago wrappers](https://github.com/trivago/fastutil-concurrent-wrapper) use
partitioned read/write locks for primitive maps. Their map wrappers would still
need an Adventara protocol to atomically coordinate blocks, dirty flags, unloads
and snapshots. The current implementation uses the already available fastutil
and JDK primitives, without a new dependency or busy-waiting on region threads.

This design removes specific shared locks and races. It does not establish a
throughput figure for hundreds or thousands of players. Validate partition wait
time, snapshot latency, allocation rate and structure lookup cost under a real
representative workload before changing the partition count or map strategy.

See the [JDK ConcurrentHashMap contract](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ConcurrentHashMap.html)
for retrieval, computation and weakly consistent iteration semantics.

## Remaining adapter responsibilities

Thread-safe cache methods do not complete the Folia migration. Blocktracker
persistence and load application no longer depend on the classic Bukkit
scheduler, but enumerating Minecraft worlds/chunks during initialization and
performing gameplay actions still need the appropriate platform ownership.
Collection safety does not make a multi-chunk piston movement a global cache
transaction across independent region threads.

See [Achievement progress and persistence](./achievements.md) for load buffering,
source reconciliation and first-unlock coordination.
