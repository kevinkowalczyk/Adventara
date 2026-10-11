package de.htwsaar.stl.adventara.blocktracker.infrastructure.cache;

import de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus;
import de.htwsaar.stl.adventara.blocktracker.domain.TrackedChunk;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.ints.IntSets;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

/**
 * Primitive chunk storage behind 64 independent locks per world. Each lock
 * protects its {@link TrackedChunk}s, which hold load ownership, local changes and
 * persistence revisions. Unloaded changes remain owned by the cache until
 * persistence acknowledges them.
 */
@Component
public class PlacedBlockCache {

    private static final int STRIPE_COUNT = 64;

    private final Map<UUID, Integer> worldIds = new ConcurrentHashMap<>();
    private final Map<Integer, WorldChunks> worlds = new ConcurrentHashMap<>();
    private final AtomicLong nextGeneration = new AtomicLong();
    private final LongSupplier generations = nextGeneration::incrementAndGet;
    private volatile boolean trackingStopped;

    public record ChunkAddress(int worldId, long chunkKey) {}

    public record ChunkLoad(int worldId, long chunkKey, long generation) {}

    public record ChunkSnapshot(
            int worldId,
            long chunkKey,
            long generation,
            long revision,
            IntSet blocks
    ) {
        public ChunkSnapshot {
            blocks = immutableCopy(blocks);
        }
    }

    public void registerWorld(UUID uuid, int worldId) {
        worldIds.putIfAbsent(uuid, worldId);
    }

    public Integer getWorldId(UUID worldUuid) {
        return worldIds.get(worldUuid);
    }

    /** Reactivates retained data; returns whether a database load is needed. */
    public boolean activateChunk(int worldId, long chunkKey) {
        ChunkStripe stripe = getOrCreateStripe(worldId, chunkKey);
        synchronized (stripe) {
            if (trackingStopped) {
                return false;
            }
            return chunk(stripe, chunkKey).activate();
        }
    }

    /** New Minecraft chunks have a known empty base and need no database query. */
    public void initializeEmptyChunk(int worldId, long chunkKey) {
        ChunkStripe stripe = getOrCreateStripe(worldId, chunkKey);
        synchronized (stripe) {
            requireTracking();
            chunk(stripe, chunkKey).initializeEmpty();
        }
    }

    public boolean isCurrentLoad(ChunkLoad load) {
        ChunkStripe stripe = findStripe(load.worldId(), load.chunkKey());
        if (stripe == null) {
            return false;
        }
        synchronized (stripe) {
            TrackedChunk chunk = stripe.chunks.get(load.chunkKey());
            return chunk != null && chunk.isLoadCurrent(load.generation());
        }
    }

    /** Applies database data and the last local change to each block atomically. */
    public boolean completeLoad(ChunkLoad load, IntSet loadedBlocks) {
        // Copy potentially large database input before holding a partition lock.
        IntSet mergedBlocks = new IntOpenHashSet(loadedBlocks);
        ChunkStripe stripe = findStripe(load.worldId(), load.chunkKey());
        if (stripe == null) {
            return false;
        }
        synchronized (stripe) {
            TrackedChunk chunk = stripe.chunks.get(load.chunkKey());
            if (chunk == null || !chunk.completeLoad(load.generation(), mergedBlocks)) {
                return false;
            }
            discardIfUnused(stripe, load.chunkKey(), chunk);
            return true;
        }
    }

    public void failLoad(ChunkLoad load) {
        ChunkStripe stripe = findStripe(load.worldId(), load.chunkKey());
        if (stripe != null) {
            synchronized (stripe) {
                TrackedChunk chunk = stripe.chunks.get(load.chunkKey());
                if (chunk != null && chunk.failLoad(load.generation())) {
                    discardIfUnused(stripe, load.chunkKey(), chunk);
                }
            }
        }
    }

    /** Reserves initial loads and retries, including recovery of unloaded overlays. */
    public List<ChunkLoad> beginPendingLoads() {
        List<ChunkLoad> loads = new ArrayList<>();
        worlds.forEach((worldId, world) -> {
            for (ChunkStripe stripe : world.stripes) {
                synchronized (stripe) {
                    for (var entry : stripe.chunks.long2ObjectEntrySet()) {
                        TrackedChunk chunk = entry.getValue();
                        if (chunk.needsLoad()) {
                            loads.add(new ChunkLoad(worldId, entry.getLongKey(), chunk.startLoad()));
                        }
                    }
                }
            }
        });
        return List.copyOf(loads);
    }

    public boolean addBlock(int worldId, long chunkKey, int blockIndex) {
        ChunkStripe stripe = getOrCreateStripe(worldId, chunkKey);
        synchronized (stripe) {
            requireTracking();
            return chunk(stripe, chunkKey).add(blockIndex);
        }
    }

    /** Returns the classification before removal, including UNKNOWN during a load. */
    public BlockPlacementStatus removeBlock(int worldId, long chunkKey, int blockIndex) {
        ChunkStripe stripe = getOrCreateStripe(worldId, chunkKey);
        synchronized (stripe) {
            requireTracking();
            return chunk(stripe, chunkKey).remove(blockIndex);
        }
    }

    public BlockPlacementStatus getPlacementStatus(int worldId, long chunkKey, int blockIndex) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);
        if (stripe == null) {
            return BlockPlacementStatus.UNKNOWN;
        }
        synchronized (stripe) {
            TrackedChunk chunk = stripe.chunks.get(chunkKey);
            return chunk == null ? BlockPlacementStatus.UNKNOWN : chunk.statusOf(blockIndex);
        }
    }

    /** Invalidates an outstanding load; dirty data stays available for retry/reload. */
    public void unloadChunk(int worldId, long chunkKey) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);
        if (stripe != null) {
            synchronized (stripe) {
                TrackedChunk chunk = stripe.chunks.get(chunkKey);
                if (chunk != null) {
                    chunk.deactivate();
                    discardIfUnused(stripe, chunkKey, chunk);
                }
            }
        }
    }

    /**
     * Captures at most limit complete chunks without clearing dirty revisions.
     * Excluded chunks let a writer attempt every dirty chunk once per save pass.
     */
    public List<ChunkSnapshot> snapshotDirtyChunks(int limit, Set<ChunkAddress> attemptedChunks) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Snapshot limit must be positive");
        }
        List<ChunkSnapshot> snapshots = new ArrayList<>();
        for (var worldEntry : worlds.entrySet()) {
            for (ChunkStripe stripe : worldEntry.getValue().stripes) {
                synchronized (stripe) {
                    for (var entry : stripe.chunks.long2ObjectEntrySet()) {
                        TrackedChunk chunk = entry.getValue();
                        int worldId = worldEntry.getKey();
                        long chunkKey = entry.getLongKey();
                        if (chunk.needsSave()
                                && !attemptedChunks.contains(new ChunkAddress(worldId, chunkKey))) {
                            snapshots.add(new ChunkSnapshot(worldId, chunkKey, chunk.generation(),
                                    chunk.revision(), chunk.blocks()));
                            if (snapshots.size() == limit) {
                                return List.copyOf(snapshots);
                            }
                        }
                    }
                }
            }
        }
        return List.copyOf(snapshots);
    }

    /** Acknowledges only this chunk generation; later changes remain dirty. */
    public void acknowledgeSave(ChunkSnapshot snapshot) {
        ChunkStripe stripe = findStripe(snapshot.worldId(), snapshot.chunkKey());
        if (stripe != null) {
            synchronized (stripe) {
                TrackedChunk chunk = stripe.chunks.get(snapshot.chunkKey());
                if (chunk != null && chunk.acknowledge(snapshot.generation(), snapshot.revision())) {
                    discardIfUnused(stripe, snapshot.chunkKey(), chunk);
                }
            }
        }
    }

    /** Freezes gameplay changes and invalidates loads before the final I/O barrier. */
    public void stopTracking() {
        trackingStopped = true;
        for (WorldChunks world : worlds.values()) {
            for (ChunkStripe stripe : world.stripes) {
                synchronized (stripe) {
                    var entries = stripe.chunks.long2ObjectEntrySet().iterator();
                    while (entries.hasNext()) {
                        TrackedChunk chunk = entries.next().getValue();
                        chunk.deactivate();
                        if (chunk.isUnused()) {
                            entries.remove();
                        }
                    }
                }
            }
        }
    }

    private TrackedChunk chunk(ChunkStripe stripe, long chunkKey) {
        return stripe.chunks.computeIfAbsent(chunkKey, ignored -> new TrackedChunk(generations));
    }

    private static void discardIfUnused(ChunkStripe stripe, long chunkKey, TrackedChunk chunk) {
        if (chunk.isUnused()) {
            stripe.chunks.remove(chunkKey);
        }
    }

    private void requireTracking() {
        if (trackingStopped) {
            throw new IllegalStateException("Block tracking has stopped");
        }
    }

    private static IntSet immutableCopy(IntSet blocks) {
        return IntSets.unmodifiable(new IntOpenHashSet(blocks));
    }

    private ChunkStripe getOrCreateStripe(int worldId, long chunkKey) {
        return worlds.computeIfAbsent(worldId, ignored -> new WorldChunks()).stripe(chunkKey);
    }

    private ChunkStripe findStripe(int worldId, long chunkKey) {
        WorldChunks world = worlds.get(worldId);
        return world == null ? null : world.stripe(chunkKey);
    }

    private static final class WorldChunks {
        private final ChunkStripe[] stripes = new ChunkStripe[STRIPE_COUNT];

        private WorldChunks() {
            for (int index = 0; index < stripes.length; index++) {
                stripes[index] = new ChunkStripe();
            }
        }

        private ChunkStripe stripe(long chunkKey) {
            return stripes[(int) HashCommon.mix(chunkKey) & (STRIPE_COUNT - 1)];
        }
    }

    /** The map is accessed exclusively under the stripe's own lock. */
    private static final class ChunkStripe {
        private final Long2ObjectMap<TrackedChunk> chunks = new Long2ObjectOpenHashMap<>();
    }
}
