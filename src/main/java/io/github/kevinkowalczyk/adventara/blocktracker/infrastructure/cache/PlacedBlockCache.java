package io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.outbound.PlacedBlockStore;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.TrackedChunk;
import io.github.kevinkowalczyk.adventara.shared.domain.ChunkKeys;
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
public final class PlacedBlockCache implements PlacedBlockStore {

    private static final int STRIPE_COUNT = 64;

    private final Map<WorldId, WorldChunks> worlds = new ConcurrentHashMap<>();
    private final AtomicLong nextGeneration = new AtomicLong();
    private final LongSupplier generations = nextGeneration::incrementAndGet;
    private volatile boolean trackingStopped;

    public record ChunkAddress(WorldId world, long chunkKey) {}

    public record ChunkLoad(WorldId world, long chunkKey, long generation) {}

    public record ChunkSnapshot(
            WorldId world,
            long chunkKey,
            long generation,
            long revision,
            IntSet blocks
    ) {
        public ChunkSnapshot {
            blocks = immutableCopy(blocks);
        }
    }

    @Override
    public boolean activate(WorldId world, int chunkX, int chunkZ) {
        long chunkKey = ChunkKeys.of(chunkX, chunkZ);
        ChunkStripe stripe = getOrCreateStripe(world, chunkKey);
        synchronized (stripe) {
            if (trackingStopped) {
                return false;
            }
            return chunk(stripe, chunkKey).activate();
        }
    }

    @Override
    public void initializeEmpty(WorldId world, int chunkX, int chunkZ) {
        long chunkKey = ChunkKeys.of(chunkX, chunkZ);
        ChunkStripe stripe = getOrCreateStripe(world, chunkKey);
        synchronized (stripe) {
            requireTracking();
            chunk(stripe, chunkKey).initializeEmpty();
        }
    }

    public boolean isCurrentLoad(ChunkLoad load) {
        ChunkStripe stripe = findStripe(load.world(), load.chunkKey());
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
        ChunkStripe stripe = findStripe(load.world(), load.chunkKey());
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
        ChunkStripe stripe = findStripe(load.world(), load.chunkKey());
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
        worlds.forEach((worldUuid, chunks) -> {
            for (ChunkStripe stripe : chunks.stripes) {
                synchronized (stripe) {
                    for (var entry : stripe.chunks.long2ObjectEntrySet()) {
                        TrackedChunk chunk = entry.getValue();
                        if (chunk.needsLoad()) {
                            loads.add(new ChunkLoad(worldUuid, entry.getLongKey(), chunk.startLoad()));
                        }
                    }
                }
            }
        });
        return List.copyOf(loads);
    }

    @Override
    public void add(BlockPosition position) {
        ChunkStripe stripe = getOrCreateStripe(position.world(), position.chunkKey());
        synchronized (stripe) {
            requireTracking();
            chunk(stripe, position.chunkKey()).add(position.localIndex());
        }
    }

    @Override
    public BlockPlacementStatus remove(BlockPosition position) {
        ChunkStripe stripe = getOrCreateStripe(position.world(), position.chunkKey());
        synchronized (stripe) {
            requireTracking();
            return chunk(stripe, position.chunkKey()).remove(position.localIndex());
        }
    }

    @Override
    public BlockPlacementStatus status(BlockPosition position) {
        ChunkStripe stripe = findStripe(position.world(), position.chunkKey());
        if (stripe == null) {
            return BlockPlacementStatus.UNKNOWN;
        }
        synchronized (stripe) {
            TrackedChunk chunk = stripe.chunks.get(position.chunkKey());
            return chunk == null ? BlockPlacementStatus.UNKNOWN : chunk.statusOf(position.localIndex());
        }
    }

    /**
     * Invalidates an outstanding load; dirty data stays available for retry/reload.
     * Ignored once tracking has stopped: the final flush owns the reserved recovery loads.
     */
    @Override
    public void unload(WorldId world, int chunkX, int chunkZ) {
        long chunkKey = ChunkKeys.of(chunkX, chunkZ);
        ChunkStripe stripe = findStripe(world, chunkKey);
        if (stripe != null) {
            synchronized (stripe) {
                if (trackingStopped) {
                    return;
                }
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
                        WorldId world = worldEntry.getKey();
                        long chunkKey = entry.getLongKey();
                        if (chunk.needsSave()
                                && !attemptedChunks.contains(new ChunkAddress(world, chunkKey))) {
                            snapshots.add(new ChunkSnapshot(world, chunkKey, chunk.generation(),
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
        ChunkStripe stripe = findStripe(snapshot.world(), snapshot.chunkKey());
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
        for (WorldChunks chunks : worlds.values()) {
            for (ChunkStripe stripe : chunks.stripes) {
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

    private ChunkStripe getOrCreateStripe(WorldId world, long chunkKey) {
        return worlds.computeIfAbsent(world, ignored -> new WorldChunks()).stripe(chunkKey);
    }

    private ChunkStripe findStripe(WorldId world, long chunkKey) {
        WorldChunks chunks = worlds.get(world);
        return chunks == null ? null : chunks.stripe(chunkKey);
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
