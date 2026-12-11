package io.github.kevinkowalczyk.adventara.blocktracker.application.service;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.cache.PlacedBlockCache;
import io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.cache.PlacedBlockCache.ChunkSnapshot;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingPlacedBlockSync;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus.NATURAL;
import static io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus.PLACED;
import static io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus.UNKNOWN;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Drives the tracking rules over the real cache. Loads are completed by the test itself,
 * so every intermediate state of a load can be observed deterministically.
 */
class PlacedBlockTrackingServiceTest {

    private static final WorldId WORLD = WorldId.of(UUID.fromString("5d4a7e0c-7b0f-4e13-9a39-3f6f0c8f9d11"));

    private final PlacedBlockCache cache = new PlacedBlockCache();
    private final RecordingPlacedBlockSync sync = new RecordingPlacedBlockSync();
    private final PlacedBlockTrackingService tracking = new PlacedBlockTrackingService(cache, sync);

    @Nested
    class StatusAt {

        @Test
        void reactivatesARetainedDirtyChunkWithoutAnotherLoad() {
            // Arrange
            tracking.chunkLoaded(WORLD, 0, 0, true);
            tracking.placed(block(5, 64, 5));
            tracking.chunkUnloaded(WORLD, 0, 0);
            int requestsBefore = sync.requests();

            // Assert: the unconfirmed data is retained but the chunk is inactive
            assertThat(cache.status(block(5, 64, 5))).isEqualTo(UNKNOWN);

            // Act
            var status = tracking.statusAt(block(5, 64, 5));

            // Assert
            assertThat(status).as("the retained marker answers once the chunk is active again").isEqualTo(PLACED);
            assertThat(tracking.statusAt(block(6, 64, 5))).isEqualTo(NATURAL);
            assertThat(cache.beginPendingLoads()).isEmpty();
            assertThat(sync.requests()).as("complete retained data needs no sync").isEqualTo(requestsBefore);
        }

        @Test
        void isUnknownUntilTheLoadOfADiscardedChunkCompletes() {
            // Arrange
            tracking.chunkLoaded(WORLD, 2, -3, true);
            tracking.chunkUnloaded(WORLD, 2, -3);
            BlockPosition stored = block(36, 6, -45);

            // Act
            var beforeLoad = tracking.statusAt(stored);
            var load = cache.beginPendingLoads().getFirst();
            var duringLoad = tracking.statusAt(stored);
            cache.completeLoad(load, new IntOpenHashSet(new int[]{stored.localIndex()}));

            // Assert
            assertThat(beforeLoad).as("a clean chunk was discarded and must be loaded again").isEqualTo(UNKNOWN);
            assertThat(duringLoad).isEqualTo(UNKNOWN);
            assertThat(tracking.statusAt(stored)).isEqualTo(PLACED);
            assertThat(tracking.statusAt(block(37, 6, -45))).isEqualTo(NATURAL);
        }
    }

    @Nested
    class ChunkLoaded {

        @Test
        void makesANewChunkNaturalWithoutRequestingALoad() {
            // Act
            tracking.chunkLoaded(WORLD, 1, 1, true);

            // Assert
            assertThat(tracking.statusAt(block(16, 0, 16))).isEqualTo(NATURAL);
            assertThat(cache.beginPendingLoads()).as("new chunks have a known empty base").isEmpty();
            assertThat(sync.requests()).isZero();
        }

        @Test
        void requestsASyncOnlyWhileTheStoredMarkersAreStillNeeded() {
            // Act
            tracking.chunkLoaded(WORLD, 0, 0, false);
            int firstRequests = sync.requests();
            var reserved = cache.beginPendingLoads();
            tracking.chunkLoaded(WORLD, 0, 0, false);

            // Assert
            assertThat(firstRequests).isEqualTo(1);
            assertThat(reserved).hasSize(1);
            assertThat(sync.requests()).as("a chunk that is already loading needs no further request")
                    .isEqualTo(1);
        }
    }

    @Nested
    class Broken {

        @Test
        void reportsUnknownDuringALoadAndTreatsTheBlockAsNaturalAfterwards() {
            // Arrange
            BlockPosition stored = block(1, -54, 2);
            tracking.chunkLoaded(WORLD, 0, 0, false);
            var load = cache.beginPendingLoads().getFirst();

            // Act
            var previous = tracking.broken(stored);
            cache.completeLoad(load, new IntOpenHashSet(new int[]{stored.localIndex()}));

            // Assert
            assertThat(previous).as("the stored marker is not yet known").isEqualTo(UNKNOWN);
            assertThat(tracking.statusAt(stored)).isEqualTo(NATURAL);
            assertThat(dirtySnapshots()).singleElement().satisfies(
                    snapshot -> assertThat(snapshot.blocks()).as("the removal wins over the stored marker").isEmpty());
        }
    }

    @Nested
    class Placed {

        @Test
        void requestsASyncWhenTheChunkStillNeedsItsStoredMarkers() {
            // Act
            tracking.placed(block(1, 70, 1));

            // Assert
            assertThat(sync.requests()).isEqualTo(1);
            assertThat(tracking.statusAt(block(1, 70, 1))).isEqualTo(PLACED);
        }

        @Test
        void isTrackedPerWorldLikeAnyOtherWorld() {
            // Arrange
            WorldId lateWorld = WorldId.of(UUID.fromString("0c3d9d2c-8c41-4b0f-8d6e-0f1d9d8e6a77"));
            tracking.chunkLoaded(lateWorld, 0, 0, true);

            // Act
            tracking.placed(new BlockPosition(lateWorld, 1, 70, 1));

            // Assert
            assertThat(tracking.statusAt(new BlockPosition(lateWorld, 1, 70, 1))).isEqualTo(PLACED);
            assertThat(tracking.statusAt(new BlockPosition(WORLD, 1, 70, 1))).as("worlds stay independent")
                    .isEqualTo(UNKNOWN);
            assertThat(dirtySnapshots()).singleElement().satisfies(
                    snapshot -> assertThat(snapshot.world()).isEqualTo(lateWorld));
        }
    }

    @Nested
    class ChunkUnloaded {

        @Test
        void alwaysRequestsASyncToPersistRetainedChanges() {
            // Arrange
            tracking.chunkLoaded(WORLD, 0, 0, true);

            // Act
            tracking.chunkUnloaded(WORLD, 0, 0);

            // Assert
            assertThat(sync.requests()).isEqualTo(1);
        }
    }

    @Nested
    class Moved {

        @Test
        void movesOnlyPlacedBlocksAndLeavesNaturalOnesAlone() {
            // Arrange
            tracking.chunkLoaded(WORLD, 0, 0, true);
            tracking.placed(block(2, 70, 3));

            // Act
            boolean moved = tracking.moved(List.of(block(1, 70, 3), block(2, 70, 3)), 1, 0, 0);

            // Assert
            assertThat(moved).isTrue();
            assertThat(tracking.statusAt(block(3, 70, 3))).as("the destination received the marker").isEqualTo(PLACED);
            assertThat(tracking.statusAt(block(2, 70, 3))).as("the vacated position is natural").isEqualTo(NATURAL);
            assertThat(tracking.statusAt(block(1, 70, 3))).isEqualTo(NATURAL);
        }

        @Test
        void changesNothingAndReportsDeferralWhenASourceMarkerIsUnknown() {
            // Arrange
            tracking.chunkLoaded(WORLD, 0, 0, true);
            tracking.placed(block(4, 70, 4));

            // The second source lies in a chunk whose markers are not loaded
            // Act
            boolean moved = tracking.moved(List.of(block(4, 70, 4), block(64, 70, 4)), 1, 0, 0);

            // Assert
            assertThat(moved).isFalse();
            assertThat(tracking.statusAt(block(4, 70, 4))).as("a placed block must not move partially").isEqualTo(PLACED);
            assertThat(tracking.statusAt(block(5, 70, 4))).isEqualTo(NATURAL);
        }

        @Test
        void movesMarkersAcrossAChunkBoundary() {
            // Arrange
            tracking.chunkLoaded(WORLD, 0, 0, true);
            tracking.chunkLoaded(WORLD, 1, 0, true);
            tracking.placed(block(15, 70, 0));

            // Act
            boolean moved = tracking.moved(List.of(block(15, 70, 0)), 1, 0, 0);

            // Assert
            assertThat(moved).isTrue();
            assertThat(tracking.statusAt(block(15, 70, 0))).isEqualTo(NATURAL);
            assertThat(tracking.statusAt(block(16, 70, 0))).isEqualTo(PLACED);
        }

        @Test
        void keepsAMarkerThatIsAlsoTheDestinationOfAnotherBlockInAChain() {
            // Arrange
            tracking.chunkLoaded(WORLD, 0, 0, true);
            tracking.placed(block(0, 70, 0));
            tracking.placed(block(1, 70, 0));

            // Act
            tracking.moved(List.of(block(0, 70, 0), block(1, 70, 0)), 1, 0, 0);

            // Assert
            assertThat(tracking.statusAt(block(0, 70, 0))).isEqualTo(NATURAL);
            assertThat(tracking.statusAt(block(1, 70, 0))).as("removals run before additions").isEqualTo(PLACED);
            assertThat(tracking.statusAt(block(2, 70, 0))).isEqualTo(PLACED);
        }
    }

    private static BlockPosition block(int x, int y, int z) {
        return new BlockPosition(WORLD, x, y, z);
    }

    private List<ChunkSnapshot> dirtySnapshots() {
        return cache.snapshotDirtyChunks(Integer.MAX_VALUE, Set.of());
    }
}
