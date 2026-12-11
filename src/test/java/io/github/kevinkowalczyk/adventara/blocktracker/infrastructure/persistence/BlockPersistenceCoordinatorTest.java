package io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.cache.PlacedBlockCache;
import io.github.kevinkowalczyk.adventara.shared.domain.ChunkKeys;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus.PLACED;
import static io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus.UNKNOWN;
import static io.github.kevinkowalczyk.adventara.testsupport.BlockPositions.at;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BlockPersistenceCoordinatorTest {

    private static final WorldId WORLD_ID = WorldId.of(UUID.fromString("0f0f5c7e-3b0b-4a34-8c1d-9d0b7d4f1a01"));
    private static final WorldId OTHER_WORLD_ID = WorldId.of(UUID.fromString("7a3c1e55-52f1-4d7b-b6f4-0b6f2d5c9e02"));
    private static final int CHUNK_X = -12;
    private static final int CHUNK_Z = 8;
    private static final long CHUNK_KEY = ChunkKeys.of(CHUNK_X, CHUNK_Z);

    private final PlacedBlockCache cache = new PlacedBlockCache();
    private final PlacedBlockRepository repository = mock(PlacedBlockRepository.class);
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
    private final BlockPersistenceCoordinator coordinator = new BlockPersistenceCoordinator(repository, cache, executor);

    @BeforeEach
    void setUp() {
        when(repository.find(any(WorldId.class), anyLong())).thenReturn(Optional.empty());
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        executor.shutdownNow();
        assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    void saveAllBlocking_ShouldRetainFailedChunksAndContinueSavingOtherChunks() {
        // Arrange
        long otherChunk = ChunkKeys.of(8, -12);
        cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
        cache.initializeEmpty(WORLD_ID, 8, -12);
        cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
        cache.add(at(WORLD_ID, 8, -12, 43));
        doThrow(new IllegalStateException("database unavailable"))
                .when(repository).save(eq(WORLD_ID), eq(CHUNK_KEY), any());

        // Act
        assertThatThrownBy(coordinator::saveAllBlocking).hasCauseInstanceOf(IllegalStateException.class);

        // Assert
        verify(repository).save(eq(WORLD_ID), eq(otherChunk), eq(new IntOpenHashSet(new int[]{43})));
        var remaining = cache.snapshotDirtyChunks(10, Set.of());
        assertThat(remaining).hasSize(1);
        assertThat(remaining.getFirst().chunkKey()).isEqualTo(CHUNK_KEY);

        // Act: a later pass retries only unconfirmed data.
        doNothing().when(repository).save(eq(WORLD_ID), eq(CHUNK_KEY), any());
        coordinator.saveAllBlocking();

        // Assert
        assertThat(cache.snapshotDirtyChunks(10, Set.of())).isEmpty();
        verify(repository, times(2)).save(eq(WORLD_ID), eq(CHUNK_KEY), any());
        verify(repository, times(1)).save(eq(WORLD_ID), eq(otherChunk), any());
    }

    @Test
    void saveAllBlocking_ShouldRetryFailedLoadsBeforeSavingTheirOverlay() {
        // Arrange
        cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
        when(repository.find(WORLD_ID, CHUNK_KEY))
                .thenThrow(new IllegalStateException("load failed"))
                .thenReturn(Optional.of(new IntOpenHashSet(new int[]{43})));

        // Act
        assertThatThrownBy(coordinator::saveAllBlocking).hasCauseInstanceOf(IllegalStateException.class);
        coordinator.saveAllBlocking();

        // Assert
        verify(repository).save(WORLD_ID, CHUNK_KEY, new IntOpenHashSet(new int[]{42, 43}));
        assertThat(cache.status(at(WORLD_ID, CHUNK_X, CHUNK_Z, 43))).isEqualTo(PLACED);
        assertThat(cache.snapshotDirtyChunks(10, Set.of())).isEmpty();
    }

    @Test
    void loadChunk_ShouldAutomaticallyRetryAFailedLoadAndSaveTheOverlay() throws Exception {
        // Arrange
        cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
        when(repository.find(WORLD_ID, CHUNK_KEY))
                .thenThrow(new IllegalStateException("temporary load failure"))
                .thenReturn(Optional.of(new IntOpenHashSet(new int[]{43})));
        CountDownLatch saved = new CountDownLatch(1);
        doAnswer(invocation -> {
            saved.countDown();
            return null;
        }).when(repository).save(eq(WORLD_ID), eq(CHUNK_KEY), any());

        // Act
        loadChunk();
        await(saved);
        coordinator.saveAllBlocking();

        // Assert
        verify(repository, times(2)).find(WORLD_ID, CHUNK_KEY);
        verify(repository).save(WORLD_ID, CHUNK_KEY, new IntOpenHashSet(new int[]{42, 43}));
        assertThat(cache.snapshotDirtyChunks(10, Set.of())).isEmpty();
    }

    @Test
    void saveAllBlocking_ShouldDeleteAnEmptySnapshot() {
        // Arrange
        cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
        cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
        coordinator.saveAllBlocking();
        cache.remove(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));

        // Act
        coordinator.saveAllBlocking();

        // Assert
        verify(repository).delete(WORLD_ID, CHUNK_KEY);
        assertThat(cache.snapshotDirtyChunks(10, Set.of())).isEmpty();
    }

    @Test
    void saveAllBlocking_ShouldPersistEveryChunkAcrossMultipleBatches() {
        // Arrange
        for (int index = 0; index < 300; index++) {
            cache.initializeEmpty(WORLD_ID, index, -index);
            cache.add(at(WORLD_ID, index, -index, index));
        }

        // Act
        coordinator.saveAllBlocking();

        // Assert
        verify(repository, times(300)).save(eq(WORLD_ID), anyLong(), any());
        assertThat(cache.snapshotDirtyChunks(10, Set.of())).isEmpty();
    }

    @Test
    void unloadAndReload_ShouldUseNewerDataWhileAnOlderSaveIsRunning() throws Exception {
        // Arrange
        cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
        cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
        CountDownLatch saveStarted = new CountDownLatch(1);
        CountDownLatch finishSave = new CountDownLatch(1);
        var writes = new ArrayList<IntSet>();
        doAnswer(invocation -> {
            IntSet blocks = invocation.getArgument(2);
            writes.add(new IntOpenHashSet(blocks));
            if (writes.size() == 1) {
                saveStarted.countDown();
                await(finishSave);
            }
            return null;
        }).when(repository).save(eq(WORLD_ID), eq(CHUNK_KEY), any());
        coordinator.requestSync();
        await(saveStarted);

        try {
            // Act
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 43));
            unloadChunk();
            loadChunk();

            // Assert
            assertThat(cache.status(at(WORLD_ID, CHUNK_X, CHUNK_Z, 43))).isEqualTo(PLACED);
        } finally {
            finishSave.countDown();
        }
        coordinator.saveAllBlocking();

        // Assert
        assertThat(writes).containsExactly(
                new IntOpenHashSet(new int[]{42}), new IntOpenHashSet(new int[]{42, 43}));
        verify(repository, never()).find(any(WorldId.class), anyLong());
    }

    @Test
    void unloadDuringLoad_ShouldRejectOldDataAndFinishTheRetainedOverlay() throws Exception {
        // Arrange
        CountDownLatch loadStarted = new CountDownLatch(1);
        CountDownLatch finishLoad = new CountDownLatch(1);
        AtomicReference<IntSet> database = new AtomicReference<>(new IntOpenHashSet(new int[]{43}));
        when(repository.find(WORLD_ID, CHUNK_KEY)).thenAnswer(invocation -> {
            loadStarted.countDown();
            await(finishLoad);
            return Optional.of(new IntOpenHashSet(database.get()));
        });
        doAnswer(invocation -> {
            database.set(new IntOpenHashSet((IntSet) invocation.getArgument(2)));
            return null;
        }).when(repository).save(eq(WORLD_ID), eq(CHUNK_KEY), any());
        loadChunk();
        await(loadStarted);

        try {
            // Act
            cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
            cache.remove(at(WORLD_ID, CHUNK_X, CHUNK_Z, 43));
            unloadChunk();
        } finally {
            finishLoad.countDown();
        }
        coordinator.saveAllBlocking();

        // Assert
        assertThat(database.get()).containsExactly(42);
        assertThat(cache.status(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42))).isEqualTo(UNKNOWN);
        assertThat(cache.snapshotDirtyChunks(10, Set.of())).isEmpty();
    }

    @Test
    void shutdown_ShouldWaitForEarlierWritesAndPersistTheLatestRevision() throws Exception {
        // Arrange
        cache.initializeEmpty(WORLD_ID, CHUNK_X, CHUNK_Z);
        cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
        CountDownLatch saveStarted = new CountDownLatch(1);
        CountDownLatch finishSave = new CountDownLatch(1);
        AtomicReference<IntSet> database = new AtomicReference<>();
        doAnswer(invocation -> {
            if (database.get() == null) {
                saveStarted.countDown();
                await(finishSave);
            }
            database.set(new IntOpenHashSet((IntSet) invocation.getArgument(2)));
            return null;
        }).when(repository).save(eq(WORLD_ID), eq(CHUNK_KEY), any());
        coordinator.requestSync();
        await(saveStarted);
        cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 43));

        // Act
        CompletableFuture<Void> shutdown = CompletableFuture.runAsync(coordinator::shutdown);
        try {
            assertThat(shutdown.isDone()).as("shutdown cannot finish before the earlier write").isFalse();
        } finally {
            finishSave.countDown();
        }
        shutdown.get(10, TimeUnit.SECONDS);
        coordinator.requestSync();

        // Assert
        assertThat(database.get()).containsExactlyInAnyOrder(42, 43);
        assertThat(executor.isShutdown()).isTrue();
        assertThat(cache.snapshotDirtyChunks(10, Set.of())).isEmpty();
        assertThatThrownBy(() -> cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 99))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shutdown_ShouldReportUnsavedChangesAndStillCloseTheExecutor() {
        // Arrange
        cache.add(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42));
        when(repository.find(WORLD_ID, CHUNK_KEY)).thenThrow(new IllegalStateException("load failed"));

        // Act
        assertThatThrownBy(coordinator::shutdown).hasCauseInstanceOf(IllegalStateException.class);

        // Assert
        assertThat(executor.isShutdown()).isTrue();
        assertThat(cache.beginPendingLoads()).as("failed shutdown must retain the overlay").hasSize(1);
        assertThat(cache.status(at(WORLD_ID, CHUNK_X, CHUNK_Z, 42))).isEqualTo(UNKNOWN);
    }

    /** What the tracking service does when gameplay touches a chunk. */
    private void loadChunk() {
        if (cache.activate(WORLD_ID, CHUNK_X, CHUNK_Z)) {
            coordinator.requestSync();
        }
    }

    private void unloadChunk() {
        cache.unload(WORLD_ID, CHUNK_X, CHUNK_Z);
        coordinator.requestSync();
    }

    private static void await(CountDownLatch latch) throws InterruptedException {
        assertThat(latch.await(10, TimeUnit.SECONDS)).as("concurrent operation must reach the expected point").isTrue();
    }
}
