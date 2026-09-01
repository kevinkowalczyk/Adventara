package de.htwsaar.stl.questplugin.minecraft.tracker.block.cache;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.longs.*;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
public class PlacedBlockCache {

    private final static int Y_OFFSET = 64;

    private final Map<UUID, Integer> worldIds = new HashMap<>();
    private final Map<Integer, Long2ObjectMap<IntSet>> blocksByChunk = new HashMap<>();
    private final Map<Integer, LongSet> dirtyChunks = new HashMap<>();
    private final Map<Integer, LongSet> pendingLoads = new HashMap<>();

    public void registerWorld(UUID uuid, int worldId) {
        worldIds.putIfAbsent(uuid, worldId);
    }

    public Integer getWorldId(UUID worldUuid) {
        return worldIds.get(worldUuid);
    }

    public boolean addBlock(int worldId, long chunkKey, int blockIndex) {
        boolean added = blocksByChunk
                .computeIfAbsent(worldId, k -> new Long2ObjectOpenHashMap<>())
                .computeIfAbsent(chunkKey, s -> new IntOpenHashSet())
                .add(blockIndex);

        if (added) {
            markDirty(worldId, chunkKey);
        }
        return added;
    }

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

    public boolean contains(int worldId, long chunkKey, int blockIndex) {
        Long2ObjectMap<IntSet> chunks = blocksByChunk.get(worldId);

        if (chunks == null) {
            return false;
        }

        IntSet blocks = chunks.get(chunkKey);
        return blocks != null && blocks.contains(blockIndex);
    }

    public boolean isChunkLoaded(int worldId, long chunkKey) {
        Long2ObjectMap<IntSet> chunks = blocksByChunk.get(worldId);
        return chunks != null && chunks.containsKey(chunkKey);
    }

    public boolean isPending(int worldId, long chunkKey) {
        LongSet pending = pendingLoads.get(worldId);
        return pending != null && pending.contains(chunkKey);
    }

    public boolean markPendingLoad(int worldId, long chunkKey) {
        return pendingLoads.computeIfAbsent(worldId, k -> new LongOpenHashSet()).add(chunkKey);
    }

    public void clearPendingLoad(int worldId, long chunkKey) {
        LongSet pending = pendingLoads.get(worldId);
        if (pending != null) {
            pending.remove(chunkKey);
        }
    }

    public void mergeLoaded(int worldId, long chunkKey, IntSet loaded) {
        blocksByChunk
                .computeIfAbsent(worldId, ignored -> new Long2ObjectOpenHashMap<>())
                .merge(chunkKey, loaded, (existing, fromDb) -> {
                    existing.addAll(fromDb);
                    return existing;
                });
    }

    public IntSet removeChunk(int worldId, long chunkKey) {
        Long2ObjectMap<IntSet> chunks = blocksByChunk.get(worldId);
        return chunks == null ? null : chunks.remove(chunkKey);
    }

    public boolean unmarkDirty(int worldId, long chunkKey) {
        LongSet dirty = dirtyChunks.get(worldId);
        return dirty != null && dirty.remove(chunkKey);
    }

    public LongSet takeDirty(int worldId) {
        LongSet dirty = dirtyChunks.get(worldId);

        if (dirty == null || dirty.isEmpty()) {
            return LongSets.EMPTY_SET;
        }
        dirtyChunks.put(worldId, new LongOpenHashSet());
        return dirty;
    }

    public Set<Integer> dirtyWorldIds() {
        return dirtyChunks.keySet();
    }

    public IntSet getBlocks(int worldId, long chunkKey) {
        Long2ObjectMap<IntSet> chunks = blocksByChunk.get(worldId);
        return chunks == null ? null : chunks.get(chunkKey);
    }

    private void markDirty(int worldId, long chunkKey) {
        dirtyChunks.computeIfAbsent(worldId, k -> new LongOpenHashSet()).add(chunkKey);
    }

    public static int encode(int x, int y, int z) {
        y += Y_OFFSET;
        return (y << 8) | (z << 4) | x;
    }

    public static long getChunkKey(int chunkX, int chunkZ) {
        return (long) chunkX & 0xFFFFFFFFL | ((long) chunkZ & 0xFFFFFFFFL) << 32;
    }
}