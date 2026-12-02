package io.github.kevinkowalczyk.adventara.blocktracker.domain;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;

import java.util.function.LongSupplier;

/**
 * Placed-block state of one chunk: which markers exist, whether the database base has been
 * loaded, and which revision has been persisted.
 *
 * <p>This class holds only rules and is not thread-safe; the owner serialises access.
 * Generation tokens identify one load or one activation period, so late callbacks of an
 * invalidated load or save are recognised and ignored.
 *
 * <p>Load states:
 * <ul>
 *   <li>{@link LoadState#UNLOADED}: database base not yet requested; local changes are an overlay.</li>
 *   <li>{@link LoadState#LOADING}: a load owns the current generation; changes remain an overlay.</li>
 *   <li>{@link LoadState#READY}: markers are complete; absent means natural.</li>
 *   <li>{@link LoadState#FAILED}: the last load failed; local changes are kept for a retry.</li>
 * </ul>
 */
public final class TrackedChunk {

    public enum LoadState { UNLOADED, LOADING, READY, FAILED }

    private final LongSupplier generations;
    // Most loaded chunks are empty; grow primitive storage only when needed.
    private IntSet blocks = new IntOpenHashSet(0);
    private final IntSet removedBlocks = new IntOpenHashSet(0);
    private LoadState state = LoadState.UNLOADED;
    private boolean active = true;
    private long generation;
    private long revision;
    private long persistedRevision;

    /** @param generations source of globally unique, increasing generation tokens */
    public TrackedChunk(LongSupplier generations) {
        this.generations = generations;
        this.generation = generations.getAsLong();
    }

    /** Marks the chunk as loaded in the world; returns whether a database load is needed. */
    public boolean activate() {
        active = true;
        return needsLoad();
    }

    /** A newly generated chunk has a known empty base and needs no database query. */
    public void initializeEmpty() {
        active = true;
        if (needsLoad()) {
            removedBlocks.clear();
            state = LoadState.READY;
        }
    }

    /** @return whether the marker was newly added */
    public boolean add(int blockIndex) {
        active = true;
        boolean added = blocks.add(blockIndex);
        removedBlocks.remove(blockIndex);
        if (added) {
            revision++;
        }
        return added;
    }

    /**
     * Removes a marker and returns the classification before the removal. Until the base is
     * loaded the removal is also recorded as a tombstone, so it wins over the stored marker.
     */
    public BlockPlacementStatus remove(int blockIndex) {
        active = true;
        BlockPlacementStatus previous = statusOf(blockIndex);
        boolean changed = blocks.remove(blockIndex);
        if (state != LoadState.READY) {
            changed |= removedBlocks.add(blockIndex);
        }
        if (changed) {
            revision++;
        }
        return previous;
    }

    /** UNKNOWN while the chunk is inactive or its base has not been loaded. */
    public BlockPlacementStatus statusOf(int blockIndex) {
        if (!active) {
            return BlockPlacementStatus.UNKNOWN;
        }
        if (blocks.contains(blockIndex)) {
            return BlockPlacementStatus.PLACED;
        }
        return state == LoadState.READY || removedBlocks.contains(blockIndex)
                ? BlockPlacementStatus.NATURAL : BlockPlacementStatus.UNKNOWN;
    }

    public boolean needsLoad() {
        return state == LoadState.UNLOADED || state == LoadState.FAILED;
    }

    /** Reserves a load and returns its generation token. */
    public long startLoad() {
        state = LoadState.LOADING;
        generation = generations.getAsLong();
        return generation;
    }

    public boolean isLoadCurrent(long loadGeneration) {
        return state == LoadState.LOADING && generation == loadGeneration;
    }

    /**
     * Applies the database base under the last local change of each block.
     *
     * @param loadedBlocks the loaded markers; ownership passes to this chunk
     * @return false if the load was invalidated meanwhile and the data was ignored
     */
    public boolean completeLoad(long loadGeneration, IntSet loadedBlocks) {
        if (!isLoadCurrent(loadGeneration)) {
            return false;
        }
        loadedBlocks.removeAll(removedBlocks);
        loadedBlocks.addAll(blocks);
        blocks = loadedBlocks;
        removedBlocks.clear();
        state = LoadState.READY;
        return true;
    }

    /** Keeps local changes and allows a retry; ignored if the load was invalidated meanwhile. */
    public boolean failLoad(long loadGeneration) {
        if (!isLoadCurrent(loadGeneration)) {
            return false;
        }
        state = LoadState.FAILED;
        return true;
    }

    /** Marks the chunk as unloaded in the world and invalidates a running load. */
    public void deactivate() {
        active = false;
        if (state == LoadState.LOADING) {
            generation = generations.getAsLong();
            state = LoadState.UNLOADED;
        }
    }

    /**
     * Records that a snapshot was persisted.
     *
     * @return false if the snapshot belongs to an older generation of this chunk
     */
    public boolean acknowledge(long snapshotGeneration, long snapshotRevision) {
        if (generation != snapshotGeneration) {
            return false;
        }
        persistedRevision = Math.max(persistedRevision, snapshotRevision);
        return true;
    }

    public boolean isDirty() {
        return revision > persistedRevision;
    }

    /** Only complete chunks may be written, otherwise a partial overlay would replace the database row. */
    public boolean needsSave() {
        return state == LoadState.READY && isDirty();
    }

    /** Inactive and fully persisted; nothing is gained by retaining the chunk. */
    public boolean isUnused() {
        return !active && !isDirty();
    }

    public LoadState loadState() {
        return state;
    }

    public long generation() {
        return generation;
    }

    public long revision() {
        return revision;
    }

    /** The live set; callers copy it while they still own the chunk. */
    public IntSet blocks() {
        return blocks;
    }
}
