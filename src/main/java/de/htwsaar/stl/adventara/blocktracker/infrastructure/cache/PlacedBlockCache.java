package de.htwsaar.stl.adventara.blocktracker.infrastructure.cache;

import de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus;
import de.htwsaar.stl.adventara.blocktracker.domain.ChunkKeys;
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
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Primitive chunk storage behind 64 independent locks per world. Each lock
 * protects load ownership, local changes and persistence revisions together.
 * Unloaded changes remain owned by the cache until persistence acknowledges them.
 */
@Component
public class PlacedBlockCache {

    private static final int Y_OFFSET = 64;
    private static final int STRIPE_COUNT = 64;

    private final Map<UUID, Integer> worldIds = new ConcurrentHashMap<>();
    private final Map<Integer, WorldChunks> worlds = new ConcurrentHashMap<>();
    private final AtomicLong nextGeneration = new AtomicLong();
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

    private enum LoadState { UNLOADED, LOADING, READY, FAILED }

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
            ChunkEntry chunk = stripe.chunks.computeIfAbsent(chunkKey, ignored -> newEntry());
            chunk.active = true;
            return chunk.needsLoad();
        }
    }

    /** Atomically activates a chunk and reserves a load only when one is needed. */
    public Optional<ChunkLoad> beginLoad(int worldId, long chunkKey) {
        ChunkStripe stripe = getOrCreateStripe(worldId, chunkKey);
        synchronized (stripe) {
            if (trackingStopped) {
                return Optional.empty();
            }
            ChunkEntry chunk = stripe.chunks.computeIfAbsent(chunkKey, ignored -> newEntry());
            chunk.active = true;
            return chunk.needsLoad()
                    ? Optional.of(startLoad(worldId, chunkKey, chunk)) : Optional.empty();
        }
    }

    /** New Minecraft chunks have a known empty base and need no database query. */
    public void initializeEmptyChunk(int worldId, long chunkKey) {
        ChunkStripe stripe = getOrCreateStripe(worldId, chunkKey);
        synchronized (stripe) {
            requireTracking();
            ChunkEntry chunk = stripe.chunks.computeIfAbsent(chunkKey, ignored -> newEntry());
            chunk.active = true;
            if (chunk.needsLoad()) {
                chunk.removedBlocks.clear();
                chunk.state = LoadState.READY;
            }
        }
    }

    public boolean isCurrentLoad(ChunkLoad load) {
        ChunkStripe stripe = findStripe(load.worldId(), load.chunkKey());
        if (stripe == null) {
            return false;
        }
        synchronized (stripe) {
            return matchesLoad(stripe.chunks.get(load.chunkKey()), load);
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
            ChunkEntry chunk = stripe.chunks.get(load.chunkKey());
            if (!matchesLoad(chunk, load)) {
                return false;
            }
            mergedBlocks.removeAll(chunk.removedBlocks);
            mergedBlocks.addAll(chunk.blocks);
            chunk.blocks = mergedBlocks;
            chunk.removedBlocks.clear();
            chunk.state = LoadState.READY;
            discardIfUnused(stripe, load.chunkKey(), chunk);
            return true;
        }
    }

    public void failLoad(ChunkLoad load) {
        ChunkStripe stripe = findStripe(load.worldId(), load.chunkKey());
        if (stripe != null) {
            synchronized (stripe) {
                ChunkEntry chunk = stripe.chunks.get(load.chunkKey());
                if (matchesLoad(chunk, load)) {
                    chunk.state = LoadState.FAILED;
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
                        ChunkEntry chunk = entry.getValue();
                        if (chunk.needsLoad()) {
                            loads.add(startLoad(worldId, entry.getLongKey(), chunk));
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
            ChunkEntry chunk = stripe.chunks.computeIfAbsent(chunkKey, ignored -> newEntry());
            chunk.active = true;
            boolean added = chunk.blocks.add(blockIndex);
            chunk.removedBlocks.remove(blockIndex);
            if (added) {
                chunk.revision++;
            }
            return added;
        }
    }

    /** Returns the classification before removal, including UNKNOWN during a load. */
    public BlockPlacementStatus removeBlock(int worldId, long chunkKey, int blockIndex) {
        ChunkStripe stripe = getOrCreateStripe(worldId, chunkKey);
        synchronized (stripe) {
            requireTracking();
            ChunkEntry chunk = stripe.chunks.computeIfAbsent(chunkKey, ignored -> newEntry());
            chunk.active = true;
            BlockPlacementStatus previous = placementStatus(chunk, blockIndex);
            boolean changed = chunk.blocks.remove(blockIndex);
            if (chunk.state != LoadState.READY) {
                changed |= chunk.removedBlocks.add(blockIndex);
            }
            if (changed) {
                chunk.revision++;
            }
            return previous;
        }
    }

    public BlockPlacementStatus getPlacementStatus(int worldId, long chunkKey, int blockIndex) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);
        if (stripe == null) {
            return BlockPlacementStatus.UNKNOWN;
        }
        synchronized (stripe) {
            ChunkEntry chunk = stripe.chunks.get(chunkKey);
            return chunk == null || !chunk.active ? BlockPlacementStatus.UNKNOWN
                    : placementStatus(chunk, blockIndex);
        }
    }

    /** Invalidates an outstanding load; dirty data stays available for retry/reload. */
    public void unloadChunk(int worldId, long chunkKey) {
        ChunkStripe stripe = findStripe(worldId, chunkKey);
        if (stripe != null) {
            synchronized (stripe) {
                ChunkEntry chunk = stripe.chunks.get(chunkKey);
                if (chunk != null) {
                    deactivate(chunk);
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
                        ChunkEntry chunk = entry.getValue();
                        int worldId = worldEntry.getKey();
                        long chunkKey = entry.getLongKey();
                        if (chunk.state == LoadState.READY && chunk.isDirty()
                                && !attemptedChunks.contains(new ChunkAddress(worldId, chunkKey))) {
                            snapshots.add(new ChunkSnapshot(worldId, chunkKey, chunk.generation,
                                    chunk.revision, chunk.blocks));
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
                ChunkEntry chunk = stripe.chunks.get(snapshot.chunkKey());
                if (chunk != null && chunk.generation == snapshot.generation()) {
                    chunk.persistedRevision = Math.max(chunk.persistedRevision, snapshot.revision());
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
                        ChunkEntry chunk = entries.next().getValue();
                        deactivate(chunk);
                        if (!chunk.isDirty()) {
                            entries.remove();
                        }
                    }
                }
            }
        }
    }

    private static BlockPlacementStatus placementStatus(ChunkEntry chunk, int blockIndex) {
        if (chunk.blocks.contains(blockIndex)) {
            return BlockPlacementStatus.PLACED;
        }
        return chunk.state == LoadState.READY || chunk.removedBlocks.contains(blockIndex)
                ? BlockPlacementStatus.NATURAL : BlockPlacementStatus.UNKNOWN;
    }

    private ChunkLoad startLoad(int worldId, long chunkKey, ChunkEntry chunk) {
        chunk.state = LoadState.LOADING;
        chunk.generation = nextGeneration.incrementAndGet();
        return new ChunkLoad(worldId, chunkKey, chunk.generation);
    }

    private ChunkEntry newEntry() {
        return new ChunkEntry(nextGeneration.incrementAndGet());
    }

    private void deactivate(ChunkEntry chunk) {
        chunk.active = false;
        if (chunk.state == LoadState.LOADING) {
            chunk.generation = nextGeneration.incrementAndGet();
            chunk.state = LoadState.UNLOADED;
        }
    }

    private static boolean matchesLoad(ChunkEntry chunk, ChunkLoad load) {
        return chunk != null && chunk.state == LoadState.LOADING && chunk.generation == load.generation();
    }

    private static void discardIfUnused(ChunkStripe stripe, long chunkKey, ChunkEntry chunk) {
        if (!chunk.active && !chunk.isDirty()) {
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

    public static int encode(int x, int y, int z) {
        return ((y + Y_OFFSET) << 8) | (z << 4) | x;
    }

    public static long getChunkKey(int chunkX, int chunkZ) {
        return ChunkKeys.of(chunkX, chunkZ);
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

    private static final class ChunkStripe {
        private final Long2ObjectMap<ChunkEntry> chunks = new Long2ObjectOpenHashMap<>();
    }

    /** Every field is accessed exclusively under the owning partition's lock. */
    private static final class ChunkEntry {
        // Most loaded chunks are empty; grow primitive storage only when needed.
        private IntSet blocks = new IntOpenHashSet(0);
        private final IntSet removedBlocks = new IntOpenHashSet(0);
        private LoadState state = LoadState.UNLOADED;
        private boolean active = true;
        private long generation;
        private long revision;
        private long persistedRevision;

        private ChunkEntry(long generation) {
            this.generation = generation;
        }

        private boolean needsLoad() {
            return state == LoadState.UNLOADED || state == LoadState.FAILED;
        }

        private boolean isDirty() {
            return revision > persistedRevision;
        }
    }
}
