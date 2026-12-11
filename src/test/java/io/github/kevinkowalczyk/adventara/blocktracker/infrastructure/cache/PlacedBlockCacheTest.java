package io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus;
import io.github.kevinkowalczyk.adventara.shared.domain.ChunkKeys;
import io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.cache.PlacedBlockCache.ChunkLoad;
import io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.cache.PlacedBlockCache.ChunkSnapshot;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus.*;
import static io.github.kevinkowalczyk.adventara.testsupport.BlockPositions.at;
import static io.github.kevinkowalczyk.adventara.testsupport.ConcurrentTestActions.runConcurrently;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlacedBlockCacheTest {

    private static final WorldId WORLD_ID = WorldId.of(UUID.fromString("0f0f5c7e-3b0b-4a34-8c1d-9d0b7d4f1a01"));
    private static final WorldId OTHER_WORLD_ID = WorldId.of(UUID.fromString("7a3c1e55-52f1-4d7b-b6f4-0b6f2d5c9e02"));
    private static final int CHUNK_X = -12;
    private static final int CHUNK_Z = 8;
    private static final long CHUNK_KEY = ChunkKeys.of(CHUNK_X, CHUNK_Z);
    private final PlacedBlockCache cache = new PlacedBlockCache();

    @Nested
    class CompleteLoad {

        @Test
        void ownsItsStorageAndAppliesTheLastLocalChange() {
            // Arrange
            var load = beginLoad();
            IntSet loaded = new IntOpenHashSet(new int[]{10, 20, 30});
            cache.remove(at(WORLD_ID, CHUNK_X, CHUNK_Z, 10));
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 10));
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 20));
            cache.remove(at(WORLD_ID, CHUNK_X, CHUNK_Z, 20));
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));

            // Act
            cache.completeLoad(load, loaded);
            loaded.clear();

            // Assert
            assertThat(dirtySnapshot().blocks())
                    .as("the last local operation must override the loaded base")
                    .containsExactlyInAnyOrder(10, 30, 42);
        }

        @Test
        void rejectsAnUnloadedGenerationAfterReload() {
            // Arrange
            var oldLoad = beginLoad();
            cache.unload(WORLD_ID, CHUNK_X, CHUNK_Z);
            var newLoad = beginLoad();

            // Act
            boolean accepted = cache.completeLoad(oldLoad, new IntOpenHashSet(new int[]{42}));
            cache.failLoad(oldLoad);
            cache.completeLoad(newLoad, new IntOpenHashSet(new int[]{43}));

            // Assert
            assertThat(accepted).as("old load callbacks must not affect a reloaded chunk").isFalse();
            assertThat(cache.status(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42))).isEqualTo(NATURAL);
            assertThat(cache.status(at(WORLD_ID, CHUNK_X, CHUNK_Z, 43))).isEqualTo(PLACED);
        }

        @Test
        void keepsARemovedMarkerRemovedWhenRacingARemoval() throws Exception {
            // Arrange
            var load = beginLoad();
            AtomicReference<BlockPlacementStatus> previous = new AtomicReference<>();

            // Act
            runConcurrently(
                    () -> cache.completeLoad(load, new IntOpenHashSet(new int[]{42})),
                    () -> previous.set(cache.remove(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42))));

            // Assert
            assertThat(previous.get()).isIn(PLACED, UNKNOWN);
            assertThat(dirtySnapshot().blocks()).isEmpty();
        }
    }

    @Nested
    class SnapshotDirtyChunks {

        @Test
        void doesNotSaveAnIncompleteLoad() {
            // Arrange
            var load = beginLoad();
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 99));

            // Act
            List<ChunkSnapshot> duringLoad = dirtySnapshots();
            cache.completeLoad(load, new IntOpenHashSet(new int[]{42}));

            // Assert
            assertThat(duringLoad).as("partial data must never overwrite the database").isEmpty();
            assertThat(dirtySnapshot().blocks()).containsExactlyInAnyOrder(42, 99);
        }

        @Test
        void retainsDirtyDataUntilAcknowledgement() {
            // Arrange
            cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));

            // Act
            ChunkSnapshot first = dirtySnapshot();
            ChunkSnapshot retry = dirtySnapshot();

            // Assert
            assertThat(retry).as("taking a snapshot is not a successful database commit").isEqualTo(first);
        }

        @Test
        void respectsTheBatchLimitAndKeepsWorldsIndependent() {
            // Arrange
            long otherChunk = ChunkKeys.of(8, -12);
            cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
            cache.initializeEmpty(WORLD_ID, 8, -12);
            cache.initializeEmpty(OTHER_WORLD_ID, CHUNK_X, CHUNK_Z);
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
            cache.add(at(WORLD_ID, 8, -12, 43));
            cache.add(at(OTHER_WORLD_ID, CHUNK_X, CHUNK_Z, 44));

            // Act
            List<ChunkSnapshot> batch = cache.snapshotDirtyChunks(1,
                    Set.of(new PlacedBlockCache.ChunkAddress(WORLD_ID, CHUNK_KEY),
                            new PlacedBlockCache.ChunkAddress(WORLD_ID, otherChunk)));

            // Assert
            assertThat(batch).hasSize(1);
            assertThat(batch.getFirst().world()).isEqualTo(OTHER_WORLD_ID);
            assertThat(batch.getFirst().blocks()).containsExactly(44);
            assertThat(dirtySnapshots()).hasSize(3);
        }
    }

    @Nested
    class UnloadChunk {

        @Test
        void keepsAnIncompleteOverlayUntilItsSaveIsAcknowledged() {
            // Arrange
            var load = beginLoad();
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
            cache.remove(at(WORLD_ID, CHUNK_X, CHUNK_Z, 43));

            // Act
            cache.unload(WORLD_ID, CHUNK_X, CHUNK_Z);
            boolean oldLoadAccepted = cache.completeLoad(load, new IntOpenHashSet(new int[]{43}));
            var recoveryLoad = cache.beginPendingLoads().getFirst();
            cache.completeLoad(recoveryLoad, new IntOpenHashSet(new int[]{43, 44}));
            ChunkSnapshot snapshot = dirtySnapshot();
            cache.acknowledgeSave(snapshot);

            // Assert
            assertThat(oldLoadAccepted).isFalse();
            assertThat(snapshot.blocks()).containsExactlyInAnyOrder(42, 44);
            assertThat(dirtySnapshots()).as("confirmed unloaded data can be discarded").isEmpty();
            assertThat(cache.status(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42))).isEqualTo(UNKNOWN);
        }

        @Test
        void doesNotInvalidateARecoveryLoadReservedByTheFinalFlush() {
            // Arrange
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
            cache.stopTracking();
            var recovery = cache.beginPendingLoads().getFirst();

            // Act
            cache.unload(WORLD_ID, CHUNK_X, CHUNK_Z);
            boolean accepted = cache.completeLoad(recovery, new IntOpenHashSet(new int[]{43}));

            // Assert
            assertThat(accepted).as("a late unload must not discard the flush's load").isTrue();
            assertThat(dirtySnapshot().blocks()).containsExactlyInAnyOrder(42, 43);
        }

        @Test
        void discardsOnlySuccessfullySavedDataWhenRacingAnAcknowledgement() throws Exception {
            // Arrange
            cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
            ChunkSnapshot snapshot = dirtySnapshot();

            // Act
            runConcurrently(() -> cache.unload(WORLD_ID, CHUNK_X, CHUNK_Z), () -> cache.acknowledgeSave(snapshot));

            // Assert
            assertThat(dirtySnapshots()).isEmpty();
            assertThat(cache.status(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42))).isEqualTo(UNKNOWN);
            assertThat(cache.beginPendingLoads()).isEmpty();
        }
    }

    @Nested
    class ActivateChunk {

        @Test
        void reusesUnconfirmedUnloadedData() {
            // Arrange
            cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
            cache.unload(WORLD_ID, CHUNK_X, CHUNK_Z);

            // Act
            boolean needsLoad = cache.activate(WORLD_ID, CHUNK_X, CHUNK_Z);

            // Assert
            assertThat(needsLoad).as("reload must use the newer cache rather than stale database data").isFalse();
            assertThat(cache.status(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42))).isEqualTo(PLACED);
            assertThat(dirtySnapshot().blocks()).containsExactly(42);
        }
    }

    @Nested
    class AcknowledgeSave {

        @Test
        void leavesLaterChangesDirty() {
            // Arrange
            cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
            ChunkSnapshot first = dirtySnapshot();
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 43));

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
        void ignoresAnOlderChunkGeneration() {
            // Arrange
            cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
            ChunkSnapshot oldSnapshot = dirtySnapshot();
            cache.acknowledgeSave(oldSnapshot);
            cache.unload(WORLD_ID, CHUNK_X, CHUNK_Z);
            cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 43));

            // Act
            cache.acknowledgeSave(oldSnapshot);

            // Assert
            assertThat(dirtySnapshot().blocks()).as("an old acknowledgement must not clean a new entry").containsExactly(43);
        }
    }

    @Nested
    class RemoveBlock {

        @Test
        void persistsADeletionAfterTheLastMarker() {
            // Arrange
            cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
            cache.acknowledgeSave(dirtySnapshot());

            // Act
            var previous = cache.remove(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));

            // Assert
            assertThat(previous).isEqualTo(PLACED);
            assertThat(dirtySnapshot().blocks()).as("empty snapshots delete the old database row").isEmpty();
        }
    }

    @Nested
    class AddBlock {

        @Test
        void doesNotLoseConcurrentWritesToTheSameChunk() throws Exception {
            // Arrange
            cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
            Runnable[] placements = new Runnable[8];
            for (int worker = 0; worker < placements.length; worker++) {
                int firstBlock = worker * 1_000;
                placements[worker] = () -> {
                    for (int index = firstBlock; index < firstBlock + 1_000; index++) {
                        cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, index));
                    }
                };
            }

            // Act
            runConcurrently(placements);

            // Assert
            assertThat(dirtySnapshot().blocks()).as("every concurrent placement must survive").hasSize(8_000);
        }
    }

    @Nested
    class BeginPendingLoads {

        @Test
        void hasExactlyOneConcurrentWinner() throws Exception {
            // Arrange
            AtomicInteger winners = new AtomicInteger();
            Runnable attempt = () -> {
                cache.activate(WORLD_ID, CHUNK_X, CHUNK_Z);
                winners.addAndGet(cache.beginPendingLoads().size());
            };

            // Act
            runConcurrently(attempt, attempt, attempt, attempt);

            // Assert
            assertThat(winners.get()).isEqualTo(1);
        }
    }

    @Nested
    class StopTracking {

        @Test
        void invalidatesLoadsAndKeepsChangesForTheFinalFlush() {
            // Arrange
            var load = beginLoad();
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));

            // Act
            cache.stopTracking();
            boolean accepted = cache.completeLoad(load, new IntOpenHashSet(new int[]{99}));
            var recovery = cache.beginPendingLoads().getFirst();
            cache.completeLoad(recovery, new IntOpenHashSet(new int[]{43}));

            // Assert
            assertThat(accepted).isFalse();
            assertThat(cache.activate(WORLD_ID, CHUNK_X, CHUNK_Z)).isFalse();
            assertThat(dirtySnapshot().blocks()).containsExactlyInAnyOrder(42, 43);
            assertThatThrownBy(() -> cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 99))).isInstanceOf(IllegalStateException.class);
        }
    }

    /** Activates the chunk and reserves its initial database load. */
    private ChunkLoad beginLoad() {
        cache.activate(WORLD_ID, CHUNK_X, CHUNK_Z);
        return cache.beginPendingLoads().getFirst();
    }

    private List<ChunkSnapshot> dirtySnapshots() {
        return cache.snapshotDirtyChunks(Integer.MAX_VALUE, Set.of());
    }

    private ChunkSnapshot dirtySnapshot() {
        return dirtySnapshots().getFirst();
    }
}
