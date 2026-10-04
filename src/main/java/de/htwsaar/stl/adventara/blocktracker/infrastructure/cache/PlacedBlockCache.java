package de.htwsaar.stl.adventara.blocktracker.infrastructure.cache;

import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.ints.IntSets;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe placed-block storage with primitive collections behind 64 locks
 * per world. A chunk's blocks, dirty flag and pending-load flag share one lock.
 * No live collection escapes the cache; persistence works on owned snapshots.
 */
@Component
public class PlacedBlockCache {

    private static final int Y_OFFSET = 64;
    private static final int STRIPE_COUNT = 64;

    private final Map<UUID, Integer> worldIds = new ConcurrentHashMap<>();
    private final Map<Integer, WorldChunks> worlds = new ConcurrentHashMap<>();

    public void registerWorld(UUID uuid, int worldId) {
        worldIds.putIfAbsent(uuid, worldId);
    }

    public Integer getWorldId(UUID worldUuid) {
        return worldIds.get(worldUuid);
    }

    public boolean addBlock(int worldId, long chunkKey, int blockIndex) {
        ChunkStripe stripe = getOrCreateStripe(worldId, chunkKey);
        synchronized (stripe) {
            boolean added = stripe.blocks.computeIfAbsent(chunkKey, ignored -> new IntOpenHashSet())
                    .add(blockIndex);
            if (added) {
                stripe.dirtyChunks.add(chunkKey);
            }
            return added;
        }
    }

    public boolean removeBlock(int worldId, long chunkKey, int blockIndex) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);

        if (stripe == null) {
            return false;
        }

        synchronized (stripe) {
            IntSet blocks = stripe.blocks.get(chunkKey);
            boolean removed = blocks != null && blocks.remove(blockIndex);
            if (removed) {
                stripe.dirtyChunks.add(chunkKey);
            }
            return removed;
        }
    }

    public boolean contains(int worldId, long chunkKey, int blockIndex) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);
        if (stripe == null) {
            return false;
        }
        synchronized (stripe) {
            IntSet blocks = stripe.blocks.get(chunkKey);
            return blocks != null && blocks.contains(blockIndex);
        }
    }

    public boolean isChunkLoaded(int worldId, long chunkKey) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);
        if (stripe == null) {
            return false;
        }
        synchronized (stripe) {
            return stripe.blocks.containsKey(chunkKey);
        }
    }

    public boolean isPending(int worldId, long chunkKey) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);
        if (stripe == null) {
            return false;
        }
        synchronized (stripe) {
            return stripe.pendingLoads.contains(chunkKey);
        }
    }

    /** Only the caller receiving true should start a database load. */
    public boolean markPendingLoad(int worldId, long chunkKey) {
        ChunkStripe stripe = getOrCreateStripe(worldId, chunkKey);
        synchronized (stripe) {
            return stripe.pendingLoads.add(chunkKey);
        }
    }

    public void clearPendingLoad(int worldId, long chunkKey) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);
        if (stripe != null) {
            synchronized (stripe) {
                stripe.pendingLoads.remove(chunkKey);
            }
        }
    }

    /** Merges into cache-owned storage, never retaining the database's set. */
    public void mergeLoaded(int worldId, long chunkKey, IntSet loaded) {
        ChunkStripe stripe = getOrCreateStripe(worldId, chunkKey);
        synchronized (stripe) {
            stripe.blocks.computeIfAbsent(chunkKey, ignored -> new IntOpenHashSet())
                    .addAll(loaded);
        }
    }

    /** Removes a chunk and returns an immutable, independent block snapshot. */
    public IntSet removeChunk(int worldId, long chunkKey) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);
        if (stripe == null) {
            return null;
        }
        synchronized (stripe) {
            return snapshot(stripe.blocks.remove(chunkKey));
        }
    }

    /**
     * Removes blocks and the dirty flag together. Returns a snapshot only if
     * the removed chunk needs saving; an empty snapshot means database deletion.
     * Pending database loads retain their separate lifecycle responsibility.
     */
    public IntSet removeDirtyChunk(int worldId, long chunkKey) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);
        if (stripe == null) {
            return null;
        }
        synchronized (stripe) {
            IntSet blocks = stripe.blocks.remove(chunkKey);
            boolean dirty = stripe.dirtyChunks.remove(chunkKey);
            return dirty ? snapshot(blocks) : null;
        }
    }

    public boolean unmarkDirty(int worldId, long chunkKey) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);
        if (stripe == null) {
            return false;
        }
        synchronized (stripe) {
            return stripe.dirtyChunks.remove(chunkKey);
        }
    }

    /**
     * Drains dirty keys per stripe without losing concurrent additions.
     * Use snapshotDirtyChunks for persistence so blocks and flags are captured together.
     */
    public LongSet takeDirty(int worldId) {
        WorldChunks world = worlds.get(worldId);
        if (world == null) {
            return LongSets.EMPTY_SET;
        }
        LongSet dirty = new LongOpenHashSet();
        for (ChunkStripe stripe : world.stripes) {
            synchronized (stripe) {
                dirty.addAll(stripe.dirtyChunks);
                stripe.dirtyChunks.clear();
            }
        }
        return LongSets.unmodifiable(dirty);
    }

    /**
     * Takes owned block snapshots and clears their dirty flags under the same
     * stripe lock. Later changes remain dirty for the next save. This is not a
     * global point-in-time snapshot: stripes and worlds remain independent.
     */
    public Map<Integer, Map<Long, IntSet>> snapshotDirtyChunks() {
        Map<Integer, Map<Long, IntSet>> snapshot = new HashMap<>();
        worlds.forEach((worldId, world) -> {
            Map<Long, IntSet> chunks = new HashMap<>();
            for (ChunkStripe stripe : world.stripes) {
                synchronized (stripe) {
                    for (long chunkKey : stripe.dirtyChunks) {
                        IntSet blocks = stripe.blocks.get(chunkKey);
                        if (blocks != null) {
                            chunks.put(chunkKey, snapshot(blocks));
                        }
                    }
                    stripe.dirtyChunks.clear();
                }
            }
            if (!chunks.isEmpty()) {
                snapshot.put(worldId, Map.copyOf(chunks));
            }
        });
        return Map.copyOf(snapshot);
    }

    /** Stable world identifiers; a world may currently have no dirty chunks. */
    public Set<Integer> dirtyWorldIds() {
        return Set.copyOf(worlds.keySet());
    }

    /** Returns an immutable copy, or null when the chunk is not cached. */
    public IntSet getBlocks(int worldId, long chunkKey) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);
        if (stripe == null) {
            return null;
        }
        synchronized (stripe) {
            return snapshot(stripe.blocks.get(chunkKey));
        }
    }

    private static IntSet snapshot(IntSet blocks) {
        return blocks == null ? null : IntSets.unmodifiable(new IntOpenHashSet(blocks));
    }

    private ChunkStripe getOrCreateStripe(int worldId, long chunkKey) {
        return worlds.computeIfAbsent(worldId, ignored -> new WorldChunks()).stripe(chunkKey);
    }

    private ChunkStripe findStripe(int worldId, long chunkKey) {
        WorldChunks world = worlds.get(worldId);
        return world == null ? null : world.stripe(chunkKey);
    }

    public static int encode(int x, int y, int z) {
        return ((y + Y_OFFSET) << 8) | (z << 4) | x;
    }

    public static long getChunkKey(int chunkX, int chunkZ) {
        return (long) chunkX & 0xFFFFFFFFL | ((long) chunkZ & 0xFFFFFFFFL) << 32;
    }

    private static final class WorldChunks {
        private final ChunkStripe[] stripes = new ChunkStripe[STRIPE_COUNT];

        private WorldChunks() {
            for (int index = 0; index < stripes.length; index++) {
                stripes[index] = new ChunkStripe();
            }
        }

        private ChunkStripe stripe(long chunkKey) {
            // Mix both coordinates; selecting only low bits would group equal X values.
            return stripes[(int) HashCommon.mix(chunkKey) & (STRIPE_COUNT - 1)];
        }
    }

    /** Every field is accessed exclusively while holding this stripe's monitor. */
    private static final class ChunkStripe {
        private final Long2ObjectMap<IntSet> blocks = new Long2ObjectOpenHashMap<>();
        private final LongSet dirtyChunks = new LongOpenHashSet();
        private final LongSet pendingLoads = new LongOpenHashSet();
    }
}
