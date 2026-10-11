package de.htwsaar.stl.adventara.blocktracker.bukkit;

import de.htwsaar.stl.adventara.blocktracker.domain.ChunkKeys;
import de.htwsaar.stl.adventara.testsupport.BlockTrackerFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus.NATURAL;
import static de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus.PLACED;
import static de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus.UNKNOWN;
import static de.htwsaar.stl.adventara.testsupport.BlockTrackerFixture.WORLD;
import static de.htwsaar.stl.adventara.testsupport.BlockTrackerFixture.WORLD_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Pins classification, load overlay, block index and world registration rules of the tracker. */
class BlockTrackerServiceImplTest {

    private final BlockTrackerFixture tracker = new BlockTrackerFixture();
    private final BlockTrackerService service = tracker.service;

    @AfterEach
    void tearDown() throws InterruptedException {
        tracker.close();
    }

    @Test
    void getPlacementStatus_ShouldReactivateARetainedDirtyChunkWithoutReadingTheDatabase() {
        // Arrange
        service.initializeEmptyChunk(WORLD, 0, 0);
        service.addBlock(WORLD, 0, 0, 5, 64, 5);
        tracker.repository.failSaves(true);
        service.unloadChunk(WORLD, 0, 0);
        assertThatThrownBy(tracker::settle).hasCauseInstanceOf(IllegalStateException.class);
        int index = (128 << 8) | (5 << 4) | 5;
        long chunkKey = ChunkKeys.of(0, 0);

        // Assert: the unconfirmed data is retained but the chunk is inactive
        assertThat(tracker.cache.getPlacementStatus(WORLD_ID, chunkKey, index)).isEqualTo(UNKNOWN);

        // Act
        var status = service.getPlacementStatus(WORLD, 0, 0, 5, 64, 5);

        // Assert
        assertThat(status).as("the retained marker answers once the chunk is active again").isEqualTo(PLACED);
        assertThat(tracker.cache.getPlacementStatus(WORLD_ID, chunkKey, index)).isEqualTo(PLACED);
        assertThat(service.getPlacementStatus(WORLD, 0, 0, 6, 64, 5)).isEqualTo(NATURAL);
        assertThat(tracker.repository.findCount()).isZero();
    }

    @Test
    void getPlacementStatus_ShouldBeUnknownUntilTheLoadOfADiscardedChunkCompletes() {
        // Arrange
        int index = (70 << 8) | (3 << 4) | 4;
        tracker.repository.givenRow(WORLD_ID, ChunkKeys.of(2, -3), index);
        tracker.service.initializeEmptyChunk(WORLD, 2, -3);
        tracker.service.unloadChunk(WORLD, 2, -3);
        tracker.settle();
        CountDownLatch finishLoad = new CountDownLatch(1);
        tracker.repository.beforeFind(() -> await(finishLoad));

        // Act
        var unknownStatus = service.getPlacementStatus(WORLD, 2, -3, 36, 6, -45);
        finishLoad.countDown();
        tracker.settle();

        // Assert
        assertThat(unknownStatus).as("a clean chunk was discarded and must be loaded again").isEqualTo(UNKNOWN);
        assertThat(service.getPlacementStatus(WORLD, 2, -3, 36, 6, -45)).isEqualTo(PLACED);
        assertThat(service.getPlacementStatus(WORLD, 2, -3, 37, 6, -45)).isEqualTo(NATURAL);
    }

    @Test
    void initializeEmptyChunk_ShouldBeNaturalImmediatelyWithoutADatabaseLoad() {
        // Arrange
        tracker.repository.givenRow(WORLD_ID, ChunkKeys.of(1, 1), 1, 2, 3);

        // Act
        service.initializeEmptyChunk(WORLD, 1, 1);
        var status = service.getPlacementStatus(WORLD, 1, 1, 16, 0, 16);
        tracker.settle();

        // Assert
        assertThat(status).isEqualTo(NATURAL);
        assertThat(tracker.repository.findCount()).as("new chunks have a known empty base").isZero();
    }

    @Test
    void removeBlock_ShouldReportUnknownDuringALoadAndTreatTheBlockAsNaturalAfterwards() throws Exception {
        // Arrange
        int index = (10 << 8) | (2 << 4) | 1;
        long chunkKey = ChunkKeys.of(0, 0);
        tracker.repository.givenRow(WORLD_ID, chunkKey, index);
        CountDownLatch loadStarted = new CountDownLatch(1);
        CountDownLatch finishLoad = new CountDownLatch(1);
        tracker.repository.beforeFind(() -> {
            loadStarted.countDown();
            await(finishLoad);
        });
        service.loadChunk(WORLD, 0, 0);
        await(loadStarted);

        // Act
        var previous = service.removeBlock(WORLD, 0, 0, 1, -54, 2);
        finishLoad.countDown();
        tracker.settle();

        // Assert
        assertThat(previous).as("the stored marker is not yet known").isEqualTo(UNKNOWN);
        assertThat(service.getPlacementStatus(WORLD, 0, 0, 1, -54, 2)).isEqualTo(NATURAL);
        assertThat(tracker.repository.row(WORLD_ID, chunkKey))
                .as("the removal wins over the stored marker and deletes the emptied row").isEmpty();
    }

    @ParameterizedTest(name = "block ({0}, {1}, {2}) is stored as index {5} in chunk ({3}, {4})")
    @CsvSource({
            "-1, -64, -1, -1, -1, 255",
            "-16, 319, -17, -1, -2, 98288",
            "17, 0, -1, 1, -1, 16625",
            "0, 63, 0, 0, 0, 32512",
            "15, 319, 15, 0, 0, 98303"
    })
    void addBlock_ShouldEncodeNegativeCoordinatesAndTheWorldHeightRangeIntoTheStoredIndex(
            int x, int y, int z, int chunkX, int chunkZ, int expectedIndex) {
        // Arrange
        service.initializeEmptyChunk(WORLD, chunkX, chunkZ);

        // Act
        service.addBlock(WORLD, chunkX, chunkZ, x, y, z);
        tracker.settle();

        // Assert
        assertThat(tracker.repository.row(WORLD_ID, ChunkKeys.of(chunkX, chunkZ)))
                .as("existing databases must stay readable")
                .hasValueSatisfying(blocks -> assertThat(blocks).containsExactly(expectedIndex));
    }

    @Test
    void unregisteredWorld_ShouldCurrentlyFailEveryTrackingCall() {
        // Arrange
        UUID lateWorld = UUID.fromString("0c3d9d2c-8c41-4b0f-8d6e-0f1d9d8e6a77");

        // Assert
        assertThatThrownBy(() -> service.addBlock(lateWorld, 0, 0, 1, 1, 1))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> service.removeBlock(lateWorld, 0, 0, 1, 1, 1))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> service.getPlacementStatus(lateWorld, 0, 0, 1, 1, 1))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> service.loadChunk(lateWorld, 0, 0)).isInstanceOf(IllegalStateException.class);
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(10, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }
}
