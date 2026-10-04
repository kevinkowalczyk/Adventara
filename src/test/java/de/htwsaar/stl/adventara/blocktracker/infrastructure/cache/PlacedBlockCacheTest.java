package de.htwsaar.stl.adventara.blocktracker.infrastructure.cache;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static de.htwsaar.stl.adventara.testsupport.ConcurrentTestActions.runConcurrently;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlacedBlockCacheTest {

    private static final int WORLD_ID = 1;
    private static final long CHUNK_KEY = PlacedBlockCache.getChunkKey(-12, 8);
    private final PlacedBlockCache cache = new PlacedBlockCache();

    @Test
    void mergeLoaded_ShouldOwnItsStorageAndKeepRuntimeChanges() {
        // Arrange
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        IntSet loaded = new IntOpenHashSet(new int[]{10, 20});

        // Act
        cache.mergeLoaded(WORLD_ID, CHUNK_KEY, loaded);
        loaded.clear();

        // Assert
        assertThat(cache.getBlocks(WORLD_ID, CHUNK_KEY))
                .as("database input must not be retained or overwrite live placements")
                .containsExactlyInAnyOrder(10, 20, 42);
    }

    @Test
    void getBlocks_ShouldReturnAnImmutableIndependentSnapshot() {
        // Arrange
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);

        // Act
        IntSet snapshot = cache.getBlocks(WORLD_ID, CHUNK_KEY);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 43);

        // Assert
        assertThat(snapshot).as("later writes must not change an existing snapshot").containsExactly(42);
        assertThatThrownBy(() -> snapshot.add(44))
                .as("callers must not mutate cache storage through returned sets")
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void snapshotDirtyChunks_ShouldRetainChangesMadeAfterTheSnapshot() {
        // Arrange
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);

        // Act
        Map<Integer, Map<Long, IntSet>> firstSave = cache.snapshotDirtyChunks();
        cache.addBlock(WORLD_ID, CHUNK_KEY, 43);
        Map<Integer, Map<Long, IntSet>> secondSave = cache.snapshotDirtyChunks();

        // Assert
        assertThat(firstSave.get(WORLD_ID).get(CHUNK_KEY))
                .as("an in-flight save must keep its original contents").containsExactly(42);
        assertThat(secondSave.get(WORLD_ID).get(CHUNK_KEY))
                .as("later changes must remain eligible for another save").containsExactlyInAnyOrder(42, 43);
        assertThat(cache.snapshotDirtyChunks()).as("captured flags must be drained").isEmpty();
    }

    @Test
    void removeBlock_ShouldPersistAnEmptySetAfterTheLastBlockWasRemoved() {
        // Arrange
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        cache.snapshotDirtyChunks();

        // Act
        boolean removed = cache.removeBlock(WORLD_ID, CHUNK_KEY, 42);
        Map<Integer, Map<Long, IntSet>> snapshot = cache.snapshotDirtyChunks();

        // Assert
        assertThat(removed).as("the last placed marker must be removable").isTrue();
        assertThat(snapshot.get(WORLD_ID)).as("empty chunks must be saved as deletions").containsKey(CHUNK_KEY);
        assertThat(snapshot.get(WORLD_ID).get(CHUNK_KEY)).as("deleted markers must not be persisted").isEmpty();
    }

    @Test
    void unchangedBlocksAndDatabaseLoads_ShouldNotCreateDirtySnapshots() {
        // Arrange
        cache.mergeLoaded(WORLD_ID, CHUNK_KEY, new IntOpenHashSet(new int[]{42}));

        // Act
        boolean addedAgain = cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        boolean removedMissing = cache.removeBlock(WORLD_ID, CHUNK_KEY, 99);

        // Assert
        assertThat(addedAgain).as("duplicate placement must not count as a change").isFalse();
        assertThat(removedMissing).as("removing a missing marker must not count as a change").isFalse();
        assertThat(cache.snapshotDirtyChunks()).as("reads and unchanged data must not need saving").isEmpty();
    }

    @Test
    void addBlock_ShouldNotLoseConcurrentWritesToTheSameChunk() throws Exception {
        // Arrange
        Runnable[] placements = new Runnable[8];
        for (int worker = 0; worker < placements.length; worker++) {
            int firstBlock = worker * 1_000;
            placements[worker] = () -> {
                for (int index = firstBlock; index < firstBlock + 1_000; index++) {
                    cache.addBlock(WORLD_ID, CHUNK_KEY, index);
                }
            };
        }

        // Act
        runConcurrently(placements);

        // Assert
        assertThat(cache.getBlocks(WORLD_ID, CHUNK_KEY))
                .as("every concurrent placement must survive in the chunk").hasSize(8_000);
        assertThat(cache.snapshotDirtyChunks().get(WORLD_ID).get(CHUNK_KEY))
                .as("saving must include all completed writes").hasSize(8_000);
    }

    @Test
    void pendingLoadsAndDuplicatePlacements_ShouldHaveExactlyOneWinner() throws Exception {
        // Arrange
        AtomicInteger loadWinners = new AtomicInteger();
        AtomicInteger placementWinners = new AtomicInteger();
        Runnable attempt = () -> {
            if (cache.markPendingLoad(WORLD_ID, CHUNK_KEY)) {
                loadWinners.incrementAndGet();
            }
            if (cache.addBlock(WORLD_ID, CHUNK_KEY, 42)) {
                placementWinners.incrementAndGet();
            }
        };

        // Act
        runConcurrently(attempt, attempt, attempt, attempt);

        // Assert
        assertThat(loadWinners.get()).as("a chunk must have at most one pending load").isEqualTo(1);
        assertThat(placementWinners.get()).as("duplicate placements must be deduplicated atomically").isEqualTo(1);
    }

    @Test
    void snapshotDirtyChunks_ShouldNotLoseFlagsWhilePlacementsContinue() throws Exception {
        // Arrange
        Set<Long> persistedChunks = new HashSet<>();
        Runnable placeBlocks = () -> {
            for (int index = 0; index < 3_000; index++) {
                cache.addBlock(WORLD_ID, PlacedBlockCache.getChunkKey(index, -index), index);
            }
        };
        Runnable collectSaves = () -> {
            for (int iteration = 0; iteration < 300; iteration++) {
                persistedChunks.addAll(cache.snapshotDirtyChunks().getOrDefault(WORLD_ID, Map.of()).keySet());
            }
        };

        // Act
        runConcurrently(placeBlocks, collectSaves);
        persistedChunks.addAll(cache.snapshotDirtyChunks().getOrDefault(WORLD_ID, Map.of()).keySet());

        // Assert
        assertThat(persistedChunks).as("every changed chunk must occur in a current or subsequent save").hasSize(3_000);
    }

    @Test
    void unloadAndAutosave_ShouldCaptureTheDirtyChunkExactlyOnce() throws Exception {
        // Arrange
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        AtomicReference<IntSet> unloaded = new AtomicReference<>();
        AtomicReference<Map<Integer, Map<Long, IntSet>>> autosaved = new AtomicReference<>();

        // Act
        runConcurrently(
                () -> unloaded.set(cache.removeDirtyChunk(WORLD_ID, CHUNK_KEY)),
                () -> autosaved.set(cache.snapshotDirtyChunks()));
        IntSet autosaveBlocks = autosaved.get().getOrDefault(WORLD_ID, Map.of()).get(CHUNK_KEY);
        int saves = (unloaded.get() == null ? 0 : 1) + (autosaveBlocks == null ? 0 : 1);

        // Assert
        assertThat(saves).as("unload and autosave must not lose or duplicate the dirty snapshot").isEqualTo(1);
        assertThat(unloaded.get() == null ? autosaveBlocks : unloaded.get())
                .as("the winning save must contain the removed chunk").containsExactly(42);
        assertThat(cache.isChunkLoaded(WORLD_ID, CHUNK_KEY)).as("unloaded blocks must leave the cache").isFalse();
    }

    @Test
    void chunksAndWorlds_ShouldKeepBlockAndDirtyStateIndependent() {
        // Arrange
        long otherChunk = PlacedBlockCache.getChunkKey(8, -12);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        cache.addBlock(WORLD_ID, otherChunk, 43);
        cache.addBlock(2, CHUNK_KEY, 44);

        // Act
        IntSet removed = cache.removeDirtyChunk(WORLD_ID, CHUNK_KEY);
        Map<Integer, Map<Long, IntSet>> snapshot = cache.snapshotDirtyChunks();

        // Assert
        assertThat(removed).as("unload must return only the requested chunk").containsExactly(42);
        assertThat(snapshot.get(WORLD_ID).get(otherChunk)).as("neighboring chunks must stay dirty").containsExactly(43);
        assertThat(snapshot.get(2).get(CHUNK_KEY)).as("another world must remain independent").containsExactly(44);
    }
}
