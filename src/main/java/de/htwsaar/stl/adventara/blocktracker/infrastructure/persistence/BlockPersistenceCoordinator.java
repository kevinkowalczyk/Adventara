package de.htwsaar.stl.adventara.blocktracker.infrastructure.persistence;

import de.htwsaar.stl.adventara.blocktracker.infrastructure.cache.PlacedBlockCache;
import de.htwsaar.stl.adventara.blocktracker.infrastructure.cache.PlacedBlockCache.ChunkAddress;
import de.htwsaar.stl.adventara.blocktracker.infrastructure.cache.PlacedBlockCache.ChunkLoad;
import de.htwsaar.stl.adventara.blocktracker.infrastructure.cache.PlacedBlockCache.ChunkSnapshot;
import it.unimi.dsi.fastutil.ints.IntSets;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * All database reads, writes, snapshots and acknowledgements use one executor.
 * Requests are coalesced; failed data stays in the cache until a later retry.
 * This component has no Bukkit dependency and never waits for a gameplay thread.
 */
@Slf4j
@Component
public class BlockPersistenceCoordinator {

    private static final int SAVE_BATCH_SIZE = 128;
    private static final int RETRY_DELAY_SECONDS = 5;

    private final PlacedBlockRepository repository;
    private final PlacedBlockCache cache;
    private final ScheduledExecutorService executor;
    private final Object lifecycleLock = new Object();

    // Guarded by lifecycleLock; database operations never hold this lock.
    private boolean workQueued;
    private ScheduledFuture<?> retryTask;
    private CompletableFuture<Void> shutdownCompletion;

    public BlockPersistenceCoordinator(
            PlacedBlockRepository repository,
            PlacedBlockCache cache,
            @Qualifier("blockTrackerExecutor") ScheduledExecutorService executor
    ) {
        this.repository = repository;
        this.cache = cache;
        this.executor = executor;
    }

    public void loadChunk(UUID world, long chunkKey) {
        // Complete chunks need only their partition lock, not the shared queue lock.
        if (cache.activateChunk(world, chunkKey)) {
            saveAll();
        }
    }

    public void unloadChunk(UUID world, long chunkKey) {
        synchronized (lifecycleLock) {
            if (shutdownCompletion == null) {
                cache.unloadChunk(world, chunkKey);
                queueWork();
            }
        }
    }

    public void saveAll() {
        synchronized (lifecycleLock) {
            if (shutdownCompletion == null) {
                queueWork();
            }
        }
    }

    /**
     * Waits behind all earlier I/O and reports any chunks this pass could not save.
     * Meant for tests and shutdown diagnostics; production code only requests {@link #saveAll()}.
     */
    public void saveAllBlocking() {
        CompletableFuture<Void> completion;
        synchronized (lifecycleLock) {
            completion = shutdownCompletion == null ? submitFlush() : shutdownCompletion;
        }
        completion.join();
    }

    /** Rejects further requests, freezes mutations and drains I/O before datasource destruction. */
    @PreDestroy
    public void shutdown() {
        CompletableFuture<Void> completion;
        synchronized (lifecycleLock) {
            if (shutdownCompletion == null) {
                cache.stopTracking();
                cancelRetry();
                shutdownCompletion = submitFlush();
            }
            completion = shutdownCompletion;
        }
        try {
            completion.join();
        } finally {
            executor.shutdown();
        }
    }

    private CompletableFuture<Void> submitFlush() {
        return CompletableFuture.runAsync(() -> {
            List<Exception> failures = runPersistencePass();
            if (!failures.isEmpty()) {
                IllegalStateException failure = new IllegalStateException(
                        "Failed to persist one or more blocktracker chunks; unsaved data remains cached");
                failures.forEach(failure::addSuppressed);
                throw failure;
            }
        }, executor);
    }

    private void queueWork() {
        if (workQueued) {
            return;
        }
        workQueued = true;
        long queuedAt = System.nanoTime();
        executor.execute(() -> {
            synchronized (lifecycleLock) {
                workQueued = false;
            }
            log.debug("Blocktracker I/O request waited {} ms", elapsedMillis(queuedAt));
            runPersistencePass();
        });
    }

    private List<Exception> runPersistencePass() {
        long startedAt = System.nanoTime();
        List<Exception> failures = new ArrayList<>();
        List<ChunkLoad> loads = cache.beginPendingLoads();

        for (ChunkLoad load : loads) {
            loadChunk(load, failures);
        }

        Set<ChunkAddress> attemptedChunks = new HashSet<>();
        long snapshotNanos = 0;

        while (true) {
            long snapshotStartedAt = System.nanoTime();
            List<ChunkSnapshot> batch = cache.snapshotDirtyChunks(SAVE_BATCH_SIZE, attemptedChunks);
            snapshotNanos += System.nanoTime() - snapshotStartedAt;
            if (batch.isEmpty()) {
                break;
            }
            for (ChunkSnapshot snapshot : batch) {
                attemptedChunks.add(new ChunkAddress(snapshot.world(), snapshot.chunkKey()));
                saveChunk(snapshot, failures);
            }
        }

        synchronized (lifecycleLock) {
            if (failures.isEmpty()) {
                cancelRetry();
            } else if (shutdownCompletion == null && retryTask == null) {
                retryTask = executor.schedule(() -> {
                    synchronized (lifecycleLock) {
                        retryTask = null;
                    }
                    runPersistencePass();
                }, RETRY_DELAY_SECONDS, TimeUnit.SECONDS);
            }
        }
        log.debug(
                "Blocktracker I/O pass: {} loads, {} saves, {} failures; snapshots {} ms, total {} ms",
                loads.size(),
                attemptedChunks.size(),
                failures.size(),
                TimeUnit.NANOSECONDS.toMillis(snapshotNanos),
                elapsedMillis(startedAt));

        return failures;
    }

    private static long elapsedMillis(long startedAt) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    }

    private void loadChunk(ChunkLoad load, List<Exception> failures) {
        if (!cache.isCurrentLoad(load)) {
            return;
        }
        try {
            cache.completeLoad(load, repository.find(load.world(), load.chunkKey()).orElse(IntSets.EMPTY_SET));
        } catch (Exception exception) {
            cache.failLoad(load);
            failures.add(exception);
            log.error("Failed to load placed blocks for world {}, chunk {}; retaining local changes",
                    load.world(), load.chunkKey(), exception);
        }
    }

    private void saveChunk(ChunkSnapshot snapshot, List<Exception> failures) {
        try {
            if (snapshot.blocks().isEmpty()) {
                repository.delete(snapshot.world(), snapshot.chunkKey());
            } else {
                repository.save(snapshot.world(), snapshot.chunkKey(), snapshot.blocks());
            }
            cache.acknowledgeSave(snapshot);
        } catch (Exception exception) {
            failures.add(exception);
            log.error("Failed to save placed blocks for world {}, chunk {}, revision {}; retaining dirty data",
                    snapshot.world(), snapshot.chunkKey(), snapshot.revision(), exception);
        }
    }

    private void cancelRetry() {
        if (retryTask != null) {
            retryTask.cancel(false);
            retryTask = null;
        }
    }
}
