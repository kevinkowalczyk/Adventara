package de.htwsaar.stl.adventara.blocktracker.infrastructure.cache;

import de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus;
import de.htwsaar.stl.adventara.blocktracker.infrastructure.cache.PlacedBlockCache.ChunkSnapshot;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus.*;
import static de.htwsaar.stl.adventara.testsupport.ConcurrentTestActions.runConcurrently;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlacedBlockCacheTest {

    private static final int WORLD_ID = 1;
    private static final long CHUNK_KEY = PlacedBlockCache.getChunkKey(-12, 8);
    private final PlacedBlockCache cache = new PlacedBlockCache();

    @Test
    void completeLoad_ShouldOwnItsStorageAndApplyTheLastLocalChange() {
        // Arrange
        var load = cache.beginLoad(WORLD_ID, CHUNK_KEY).orElseThrow();
        IntSet loaded = new IntOpenHashSet(new int[]{10, 20, 30});
        cache.removeBlock(WORLD_ID, CHUNK_KEY, 10);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 10);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 20);
        cache.removeBlock(WORLD_ID, CHUNK_KEY, 20);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);

        // Act
        cache.completeLoad(load, loaded);
        loaded.clear();

        // Assert
        assertThat(dirtySnapshot().blocks())
                .as("the last local operation must override the loaded base")
                .containsExactlyInAnyOrder(10, 30, 42);
    }

    @Test
    void snapshotDirtyChunks_ShouldNotSaveAnIncompleteLoad() {
        // Arrange
        var load = cache.beginLoad(WORLD_ID, CHUNK_KEY).orElseThrow();
        cache.addBlock(WORLD_ID, CHUNK_KEY, 99);

        // Act
        List<ChunkSnapshot> duringLoad = dirtySnapshots();
        cache.completeLoad(load, new IntOpenHashSet(new int[]{42}));

        // Assert
        assertThat(duringLoad).as("partial data must never overwrite the database").isEmpty();
        assertThat(dirtySnapshot().blocks()).containsExactlyInAnyOrder(42, 99);
    }

    @Test
    void removeBlock_ShouldReportUnknownAndKeepATombstoneDuringLoad() {
        // Arrange
        var load = cache.beginLoad(WORLD_ID, CHUNK_KEY).orElseThrow();

        // Act
        var previous = cache.removeBlock(WORLD_ID, CHUNK_KEY, 42);
        cache.completeLoad(load, new IntOpenHashSet(new int[]{42}));

        // Assert
        assertThat(previous).as("an unloaded marker cannot be classified as natural").isEqualTo(UNKNOWN);
        assertThat(cache.getPlacementStatus(WORLD_ID, CHUNK_KEY, 42)).isEqualTo(NATURAL);
        assertThat(dirtySnapshot().blocks()).as("the loaded marker must stay removed").isEmpty();
    }

    @Test
    void completeLoad_ShouldCacheAnEmptyDatabaseResultWithoutDirtyingIt() {
        // Arrange
        var load = cache.beginLoad(WORLD_ID, CHUNK_KEY).orElseThrow();

        // Act
        cache.completeLoad(load, new IntOpenHashSet());

        // Assert
        assertThat(cache.getPlacementStatus(WORLD_ID, CHUNK_KEY, 42)).isEqualTo(NATURAL);
        assertThat(cache.beginLoad(WORLD_ID, CHUNK_KEY)).as("empty loaded chunks need no repeat query").isEmpty();
        assertThat(dirtySnapshots()).isEmpty();
    }

    @Test
    void failLoad_ShouldAllowRetryAndPreserveLocalChanges() {
        // Arrange
        var failedLoad = cache.beginLoad(WORLD_ID, CHUNK_KEY).orElseThrow();
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);

        // Act
        cache.failLoad(failedLoad);
        var retry = cache.beginPendingLoads().getFirst();
        cache.completeLoad(retry, new IntOpenHashSet(new int[]{43}));

        // Assert
        assertThat(cache.completeLoad(failedLoad, new IntOpenHashSet(new int[]{99})))
                .as("failed load ownership must not apply to the retry").isFalse();
        assertThat(dirtySnapshot().blocks()).containsExactlyInAnyOrder(42, 43);
    }

    @Test
    void completeLoad_ShouldRejectAnUnloadedGenerationAfterReload() {
        // Arrange
        var oldLoad = cache.beginLoad(WORLD_ID, CHUNK_KEY).orElseThrow();
        cache.unloadChunk(WORLD_ID, CHUNK_KEY);
        var newLoad = cache.beginLoad(WORLD_ID, CHUNK_KEY).orElseThrow();

        // Act
        boolean accepted = cache.completeLoad(oldLoad, new IntOpenHashSet(new int[]{42}));
        cache.failLoad(oldLoad);
        cache.completeLoad(newLoad, new IntOpenHashSet(new int[]{43}));

        // Assert
        assertThat(accepted).as("old load callbacks must not affect a reloaded chunk").isFalse();
        assertThat(cache.getPlacementStatus(WORLD_ID, CHUNK_KEY, 42)).isEqualTo(NATURAL);
        assertThat(cache.getPlacementStatus(WORLD_ID, CHUNK_KEY, 43)).isEqualTo(PLACED);
    }

    @Test
    void unloadChunk_ShouldKeepAnIncompleteOverlayUntilItsSaveIsAcknowledged() {
        // Arrange
        var load = cache.beginLoad(WORLD_ID, CHUNK_KEY).orElseThrow();
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        cache.removeBlock(WORLD_ID, CHUNK_KEY, 43);

        // Act
        cache.unloadChunk(WORLD_ID, CHUNK_KEY);
        boolean oldLoadAccepted = cache.completeLoad(load, new IntOpenHashSet(new int[]{43}));
        var recoveryLoad = cache.beginPendingLoads().getFirst();
        cache.completeLoad(recoveryLoad, new IntOpenHashSet(new int[]{43, 44}));
        ChunkSnapshot snapshot = dirtySnapshot();
        cache.acknowledgeSave(snapshot);

        // Assert
        assertThat(oldLoadAccepted).isFalse();
        assertThat(snapshot.blocks()).containsExactlyInAnyOrder(42, 44);
        assertThat(dirtySnapshots()).as("confirmed unloaded data can be discarded").isEmpty();
        assertThat(cache.getPlacementStatus(WORLD_ID, CHUNK_KEY, 42)).isEqualTo(UNKNOWN);
    }

    @Test
    void beginLoad_ShouldReuseUnconfirmedUnloadedData() {
        // Arrange
        cache.initializeEmptyChunk(WORLD_ID, CHUNK_KEY);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        cache.unloadChunk(WORLD_ID, CHUNK_KEY);

        // Act
        var load = cache.beginLoad(WORLD_ID, CHUNK_KEY);

        // Assert
        assertThat(load).as("reload must use the newer cache rather than stale database data").isEmpty();
        assertThat(cache.getPlacementStatus(WORLD_ID, CHUNK_KEY, 42)).isEqualTo(PLACED);
        assertThat(dirtySnapshot().blocks()).containsExactly(42);
    }

    @Test
    void acknowledgeSave_ShouldLeaveLaterChangesDirty() {
        // Arrange
        cache.initializeEmptyChunk(WORLD_ID, CHUNK_KEY);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        ChunkSnapshot first = dirtySnapshot();
        cache.addBlock(WORLD_ID, CHUNK_KEY, 43);

        // Act
        cache.acknowledgeSave(first);
        ChunkSnapshot second = dirtySnapshot();
        cache.acknowledgeSave(second);

        // Assert
        assertThat(first.blocks()).as("snapshots must own their immutable data").containsExactly(42);
        assertThatThrownBy(() -> first.blocks().add(99)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(second.blocks()).containsExactlyInAnyOrder(42, 43);
        assertThat(dirtySnapshots()).isEmpty();
    }

    @Test
    void snapshotDirtyChunks_ShouldRetainDirtyDataUntilAcknowledgement() {
        // Arrange
        cache.initializeEmptyChunk(WORLD_ID, CHUNK_KEY);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);

        // Act
        ChunkSnapshot first = dirtySnapshot();
        ChunkSnapshot retry = dirtySnapshot();

        // Assert
        assertThat(retry).as("taking a snapshot is not a successful database commit").isEqualTo(first);
    }

    @Test
    void acknowledgeSave_ShouldIgnoreAnOlderChunkGeneration() {
        // Arrange
        cache.initializeEmptyChunk(WORLD_ID, CHUNK_KEY);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        ChunkSnapshot oldSnapshot = dirtySnapshot();
        cache.acknowledgeSave(oldSnapshot);
        cache.unloadChunk(WORLD_ID, CHUNK_KEY);
        cache.initializeEmptyChunk(WORLD_ID, CHUNK_KEY);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 43);

        // Act
        cache.acknowledgeSave(oldSnapshot);

        // Assert
        assertThat(dirtySnapshot().blocks()).as("an old acknowledgement must not clean a new entry").containsExactly(43);
    }

    @Test
    void removeBlock_ShouldPersistADeletionAfterTheLastMarker() {
        // Arrange
        cache.initializeEmptyChunk(WORLD_ID, CHUNK_KEY);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        cache.acknowledgeSave(dirtySnapshot());

        // Act
        var previous = cache.removeBlock(WORLD_ID, CHUNK_KEY, 42);

        // Assert
        assertThat(previous).isEqualTo(PLACED);
        assertThat(dirtySnapshot().blocks()).as("empty snapshots delete the old database row").isEmpty();
    }

    @Test
    void unchangedBlocks_ShouldNotBecomeDirty() {
        // Arrange
        var load = cache.beginLoad(WORLD_ID, CHUNK_KEY).orElseThrow();
        cache.completeLoad(load, new IntOpenHashSet(new int[]{42}));

        // Act
        boolean addedAgain = cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        var removedMissing = cache.removeBlock(WORLD_ID, CHUNK_KEY, 99);

        // Assert
        assertThat(addedAgain).isFalse();
        assertThat(removedMissing).isEqualTo(NATURAL);
        assertThat(dirtySnapshots()).isEmpty();
    }

    @Test
    void addBlock_ShouldNotLoseConcurrentWritesToTheSameChunk() throws Exception {
        // Arrange
        cache.initializeEmptyChunk(WORLD_ID, CHUNK_KEY);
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
        assertThat(dirtySnapshot().blocks()).as("every concurrent placement must survive").hasSize(8_000);
    }

    @Test
    void beginLoad_ShouldHaveExactlyOneConcurrentWinner() throws Exception {
        // Arrange
        AtomicInteger winners = new AtomicInteger();
        Runnable attempt = () -> cache.beginLoad(WORLD_ID, CHUNK_KEY).ifPresent(load -> winners.incrementAndGet());

        // Act
        runConcurrently(attempt, attempt, attempt, attempt);

        // Assert
        assertThat(winners.get()).isEqualTo(1);
    }

    @Test
    void unloadAndAcknowledgement_ShouldDiscardOnlySuccessfullySavedData() throws Exception {
        // Arrange
        cache.initializeEmptyChunk(WORLD_ID, CHUNK_KEY);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        ChunkSnapshot snapshot = dirtySnapshot();

        // Act
        runConcurrently(() -> cache.unloadChunk(WORLD_ID, CHUNK_KEY), () -> cache.acknowledgeSave(snapshot));

        // Assert
        assertThat(dirtySnapshots()).isEmpty();
        assertThat(cache.getPlacementStatus(WORLD_ID, CHUNK_KEY, 42)).isEqualTo(UNKNOWN);
        assertThat(cache.beginPendingLoads()).isEmpty();
    }

    @Test
    void completeLoadAndRemoval_ShouldNotRestoreARemovedMarker() throws Exception {
        // Arrange
        var load = cache.beginLoad(WORLD_ID, CHUNK_KEY).orElseThrow();
        AtomicReference<BlockPlacementStatus> previous = new AtomicReference<>();

        // Act
        runConcurrently(
                () -> cache.completeLoad(load, new IntOpenHashSet(new int[]{42})),
                () -> previous.set(cache.removeBlock(WORLD_ID, CHUNK_KEY, 42)));

        // Assert
        assertThat(previous.get()).isIn(PLACED, UNKNOWN);
        assertThat(dirtySnapshot().blocks()).isEmpty();
    }

    @Test
    void snapshotDirtyChunks_ShouldRespectTheBatchLimitAndKeepWorldsIndependent() {
        // Arrange
        long otherChunk = PlacedBlockCache.getChunkKey(8, -12);
        cache.initializeEmptyChunk(WORLD_ID, CHUNK_KEY);
        cache.initializeEmptyChunk(WORLD_ID, otherChunk);
        cache.initializeEmptyChunk(2, CHUNK_KEY);
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);
        cache.addBlock(WORLD_ID, otherChunk, 43);
        cache.addBlock(2, CHUNK_KEY, 44);

        // Act
        List<ChunkSnapshot> batch = cache.snapshotDirtyChunks(1,
                Set.of(new PlacedBlockCache.ChunkAddress(WORLD_ID, CHUNK_KEY),
                        new PlacedBlockCache.ChunkAddress(WORLD_ID, otherChunk)));

        // Assert
        assertThat(batch).hasSize(1);
        assertThat(batch.getFirst().worldId()).isEqualTo(2);
        assertThat(batch.getFirst().blocks()).containsExactly(44);
        assertThat(dirtySnapshots()).hasSize(3);
    }

    @Test
    void stopTracking_ShouldInvalidateLoadsAndKeepChangesForTheFinalFlush() {
        // Arrange
        var load = cache.beginLoad(WORLD_ID, CHUNK_KEY).orElseThrow();
        cache.addBlock(WORLD_ID, CHUNK_KEY, 42);

        // Act
        cache.stopTracking();
        boolean accepted = cache.completeLoad(load, new IntOpenHashSet(new int[]{99}));
        var recovery = cache.beginPendingLoads().getFirst();
        cache.completeLoad(recovery, new IntOpenHashSet(new int[]{43}));

        // Assert
        assertThat(accepted).isFalse();
        assertThat(cache.beginLoad(WORLD_ID, CHUNK_KEY)).isEmpty();
        assertThatThrownBy(() -> cache.addBlock(WORLD_ID, CHUNK_KEY, 99)).isInstanceOf(IllegalStateException.class);
        assertThat(dirtySnapshot().blocks()).containsExactlyInAnyOrder(42, 43);
    }

    private List<ChunkSnapshot> dirtySnapshots() {
        return cache.snapshotDirtyChunks(Integer.MAX_VALUE, Set.of());
    }

    private ChunkSnapshot dirtySnapshot() {
        return dirtySnapshots().getFirst();
    }
}
