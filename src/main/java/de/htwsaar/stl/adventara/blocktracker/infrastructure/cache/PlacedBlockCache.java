package de.htwsaar.stl.adventara.blocktracker.infrastructure.cache;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.ints.IntSets;
import it.unimi.dsi.fastutil.longs.*;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory cache of player-placed blocks, organized per world and chunk.
 *
 * <p>All mutating and reading methods are expected to be called from the
 * Bukkit main thread. This class contains no synchronization and is not
 * thread-safe by itself — thread-safety is achieved by the calling service
 * layer always confining access to the main thread (see
 * {@code BlockTrackerServiceImpl} and {@code BlockPersistenceCoordinator}).
 */
@Component
public class PlacedBlockCache {

    private final static int Y_OFFSET = 64;

    private final Map<UUID, Integer> worldIds = new ConcurrentHashMap<>();
    private final Map<Integer, Long2ObjectMap<IntSet>> blocksByChunk = new ConcurrentHashMap<>();
    private final Map<Integer, LongSet> dirtyChunks = new ConcurrentHashMap<>();
    private final Map<Integer, LongSet> pendingLoads = new ConcurrentHashMap<>();

    /**
     * Registers a world's internal database id under its Bukkit UUID.
     *
     * <p>If the world is already registered, this call has no effect
     * (the existing id is kept).
     */
    public void registerWorld(UUID uuid, int worldId) {
        worldIds.putIfAbsent(uuid, worldId);
    }

    /**
     * Looks up the internal database id for a world.
     *
     * @return the world's id, or {@code null} if the world has not been
     *         registered via {@link #registerWorld(UUID, int)}
     */
    public Integer getWorldId(UUID worldUuid) {
        return worldIds.get(worldUuid);
    }

    /**
     * Marks a block as placed within the given chunk.
     *
     * <p>Creates the chunk's block set if it does not exist yet. If the
     * block was actually added (i.e. it was not already marked as placed),
     * the chunk is marked dirty so it gets picked up by the next save.
     *
     * @return {@code true} if the block was newly added, {@code false} if
     *         it was already marked as placed
     */
    public boolean addBlock(int worldId, long chunkKey, int blockIndex) {
        boolean added = blocksByChunk
                .computeIfAbsent(worldId, k -> Long2ObjectMaps.synchronize(new Long2ObjectOpenHashMap<>()))
                .computeIfAbsent(chunkKey, s -> IntSets.synchronize(new IntOpenHashSet()))
                .add(blockIndex);

        if (added) {
            markDirty(worldId, chunkKey);
        }
        return added;
    }

    /**
     * Removes a block's placed-marker from the given chunk.
     *
     * <p>If the block was actually removed, the chunk is marked dirty so
     * the change gets persisted on the next save. Does nothing if the
     * chunk is not currently loaded in the cache.
     *
     * @return {@code true} if the block was marked as placed and has now
     *         been removed, {@code false} otherwise
     */
    public boolean removeBlock(int worldId, long chunkKey, int blockIndex) {
        Long2ObjectMap<IntSet> chunks = blocksByChunk.get(worldId);

        if (chunks == null) {
            return false;
        }

        IntSet blocks = chunks.get(chunkKey);
        boolean removed = blocks != null && blocks.remove(blockIndex);

        if (removed) {
            markDirty(worldId, chunkKey);
        }

        return removed;
    }

    /**
     * Checks whether the given block is currently marked as placed.
     *
     * <p>Returns {@code false} if the chunk is not loaded in the cache,
     * regardless of what may be stored in the database.
     */
    public boolean contains(int worldId, long chunkKey, int blockIndex) {
        Long2ObjectMap<IntSet> chunks = blocksByChunk.get(worldId);

        if (chunks == null) {
            return false;
        }

        IntSet blocks = chunks.get(chunkKey);
        return blocks != null && blocks.contains(blockIndex);
    }

    /**
     * Checks whether a chunk's block data is currently present in the cache.
     *
     * <p>This does not indicate whether a load is in progress for the
     * chunk — see {@link #isPending(int, long)} for that.
     */
    public boolean isChunkLoaded(int worldId, long chunkKey) {
        Long2ObjectMap<IntSet> chunks = blocksByChunk.get(worldId);
        return chunks != null && chunks.containsKey(chunkKey);
    }

    /**
     * Checks whether an asynchronous load for the given chunk is currently
     * in progress (i.e. has been started via {@link #markPendingLoad(int, long)}
     * but not yet resolved via {@link #clearPendingLoad(int, long)}).
     */
    public boolean isPending(int worldId, long chunkKey) {
        LongSet pending = pendingLoads.get(worldId);
        return pending != null && pending.contains(chunkKey);
    }

    /**
     * Marks a chunk as currently being loaded from persistent storage.
     *
     * <p>Intended to prevent duplicate concurrent loads of the same chunk:
     * callers should only start a load if this method returns {@code true}.
     *
     * @return {@code true} if the chunk was not already pending (i.e. the
     *         caller should proceed with the load), {@code false} if a
     *         load for this chunk is already in progress
     */
    public boolean markPendingLoad(int worldId, long chunkKey) {
        return pendingLoads.computeIfAbsent(worldId, k -> LongSets.synchronize(new LongOpenHashSet())).add(chunkKey);
    }

    /**
     * Clears the pending-load marker for a chunk, e.g. once its data has
     * been fetched from persistent storage. Does nothing if the chunk was
     * not marked as pending.
     */
    public void clearPendingLoad(int worldId, long chunkKey) {
        LongSet pending = pendingLoads.get(worldId);
        if (pending != null) {
            pending.remove(chunkKey);
        }
    }

    /**
     * Merges block data loaded from persistent storage into the cache.
     *
     * <p>If the chunk already has cached data (e.g. because blocks were
     * placed/removed while the load was in flight), the loaded data is
     * added to the existing set rather than replacing it, so that changes
     * made in the meantime are not lost.
     */
    public void mergeLoaded(int worldId, long chunkKey, IntSet loaded) {
        blocksByChunk
                .computeIfAbsent(worldId, ignored -> Long2ObjectMaps.synchronize(new Long2ObjectOpenHashMap<>()))
                .merge(chunkKey, loaded, (existing, fromDb) -> {
                    existing.addAll(fromDb);
                    return existing;
                });
    }

    /**
     * Removes a chunk's block data from the cache entirely, e.g. when the
     * chunk is unloaded.
     *
     * @return the chunk's block set as it was before removal, or
     *         {@code null} if the chunk was not loaded in the cache
     */
    public IntSet removeChunk(int worldId, long chunkKey) {
        Long2ObjectMap<IntSet> chunks = blocksByChunk.get(worldId);
        return chunks == null ? null : chunks.remove(chunkKey);
    }

    /**
     * Clears the dirty flag for a single chunk without saving it, e.g.
     * when the caller is about to persist and remove the chunk itself
     * (see chunk unload handling).
     *
     * @return {@code true} if the chunk was marked dirty and has now been
     *         unmarked, {@code false} if it was not dirty
     */
    public boolean unmarkDirty(int worldId, long chunkKey) {
        LongSet dirty = dirtyChunks.get(worldId);
        return dirty != null && dirty.remove(chunkKey);
    }

    /**
     * Atomically takes and clears the set of dirty chunk keys for a world.
     *
     * <p>This is a swap operation: the current dirty set is returned and
     * replaced with a fresh, empty one, so that any blocks marked dirty
     * after this call (e.g. while a save triggered by the returned set is
     * still in flight) are captured by a future save instead of being lost.
     *
     * @return the chunk keys that were dirty at the time of the call, or
     *         an empty set if none were dirty
     */
    public LongSet takeDirty(int worldId) {
        LongSet dirty = dirtyChunks.get(worldId);

        if (dirty == null || dirty.isEmpty()) {
            return LongSets.EMPTY_SET;
        }
        dirtyChunks.put(worldId, new LongOpenHashSet());
        return dirty;
    }

    /**
     * Returns the ids of all worlds that currently have at least one dirty
     * chunk tracked (note: an entry may exist with an empty dirty set,
     * callers should not assume every returned id has pending changes).
     */
    public Set<Integer> dirtyWorldIds() {
        return dirtyChunks.keySet();
    }

    /**
     * Looks up the raw block set for a chunk without any copying.
     *
     * <p>Callers that need to persist or otherwise retain this data beyond
     * the current call should make a defensive copy, since the returned
     * set may still be mutated by subsequent {@link #addBlock} /
     * {@link #removeBlock} calls.
     *
     * @return the chunk's block set, or {@code null} if the chunk is not
     *         loaded in the cache
     */
    public IntSet getBlocks(int worldId, long chunkKey) {
        Long2ObjectMap<IntSet> chunks = blocksByChunk.get(worldId);
        return chunks == null ? null : chunks.get(chunkKey);
    }

    private void markDirty(int worldId, long chunkKey) {
        dirtyChunks.computeIfAbsent(worldId, k -> new LongOpenHashSet()).add(chunkKey);
    }

    /**
     * Encodes a block's position within a chunk (local x/z in {@code 0..15},
     * world y shifted by {@link #Y_OFFSET} to support negative heights)
     * into a single compact integer for storage in an {@link IntSet}.
     */
    public static int encode(int x, int y, int z) {
        y += Y_OFFSET;
        return (y << 8) | (z << 4) | x;
    }

    /**
     * Combines chunk coordinates into a single {@code long} key suitable
     * for use in a {@link Long2ObjectMap} / {@link LongSet}.
     */
    public static long getChunkKey(int chunkX, int chunkZ) {
        return (long) chunkX & 0xFFFFFFFFL | ((long) chunkZ & 0xFFFFFFFFL) << 32;
    }
}