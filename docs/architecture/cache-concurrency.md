# Cache Concurrency

Caches may be called from independent Folia regions and persistence executors.
Collection safety belongs to the cache; Bukkit scheduling, login generations and
whole gameplay transactions belong to their callers.

## Storage decisions

| Cache                 | Storage and synchronization                                                        | Returned data                                                               |
|-----------------------|------------------------------------------------------------------------------------|-----------------------------------------------------------------------------|
| Placed blocks         | Concurrent world registry, 64 independently locked primitive partitions per world  | Immutable copies of block sets                                              |
| Structures            | Nested concurrent maps, immutable scan results; world mutations use `compute`      | Shared immutable geometry                                                   |
| Player discoveries    | Concurrent player/world maps and sets; player mutations use `compute`              | Immutable copies at every collection level                                  |
| Quest status          | Concurrent player/quest maps; player mutations use `compute`                       | Immutable maps of enum values                                               |
| Quest progress        | Concurrent player/quest maps; synchronized progress objects                        | Immutable map structure; use `QuestProgress.snapshot()` for value snapshots |
| Skills                | Concurrent player/skill maps; synchronized skill reads and writes                  | Immutable map structure; use `Skill.snapshot()` for value snapshots         |
| Campaigns             | Concurrent player registry with statuses and tracked selection in one player entry | Immutable status maps                                                       |
| Achievements          | Concurrent player/type maps with immutable achievement values                      | Independent immutable collections                                           |
| Player dirty versions | Concurrent map, monotonic version allocation and conditional removal               | Copied player IDs                                                           |

## Placed blocks

A mixed packed chunk key selects one of 64 partitions. Each partition owns its
primitive chunk map, dirty chunk set and pending-load set. All access to those
collections happens while holding that partition's monitor. Block indexes and
chunk keys remain primitive on the normal placement, break and lookup paths.

This avoids a shared lock for every chunk in a world and nested locks for the
map and each block set. Chunks assigned to the same partition still contend;
64 is an initial bounded-memory trade-off, not a measured optimum. A busy single
chunk must serialize mutations regardless of partition count.

`snapshotDirtyChunks()` copies block data and clears its dirty flags under the
same partition lock. An update after the copy creates a dirty flag for a later
save. Persistence does not traverse a live `IntSet`. `removeDirtyChunk()` removes
the block set and decides whether it needs saving in one operation, avoiding a
race between separate removal and dirty-flag calls. Empty dirty sets remain in
snapshots so persistence can delete old database rows.

`mergeLoaded()` always merges into cache-owned storage. Neither database input
nor returned block sets expose the mutable cache. `takeDirty()` remains available
for compatibility, but persistence uses the combined snapshot operation.

Partition locks cover copying, not database I/O. Very large block sets can still
extend the time other chunks in that partition wait. Copy-on-write per placement
would instead copy a whole set on every change, so it is deliberately avoided.

World partition metadata remains allocated for worlds touched during this plugin
lifetime; unloading chunks removes their block data.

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

## Remaining adapter and persistence responsibilities

Thread-safe cache methods do not complete the Folia migration. Blocktracker
adapters still use the classic Bukkit scheduler. Chunk-load callbacks need an
ownership/generation check so a result cannot repopulate an unloaded chunk, and
a pending database merge can currently reintroduce a marker removed during that
load. Those are load-lifecycle concerns beyond collection synchronization.

Block persistence also needs per-chunk write ordering and save-failure recovery:
multiple asynchronous saves can complete out of order, and draining a dirty flag
is not a successful database commit. The snapshot API fixes concurrent capture,
but does not change those existing persistence guarantees.
