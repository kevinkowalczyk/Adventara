package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.blocktracker.bukkit.BlockTrackerService;
import de.htwsaar.stl.adventara.blocktracker.bukkit.BlockTrackerServiceImpl;
import de.htwsaar.stl.adventara.blocktracker.infrastructure.cache.PlacedBlockCache;
import de.htwsaar.stl.adventara.blocktracker.infrastructure.persistence.BlockPersistenceCoordinator;

import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The real tracker stack (cache, coordinator on a dedicated executor, tracking service)
 * over an in-memory repository, for tests that exercise classification and persistence rules.
 */
public final class BlockTrackerFixture implements AutoCloseable {

    public static final UUID WORLD = UUID.fromString("5d4a7e0c-7b0f-4e13-9a39-3f6f0c8f9d11");
    public static final int WORLD_ID = 1;

    public final PlacedBlockCache cache = new PlacedBlockCache();
    public final InMemoryPlacedBlockRepository repository = new InMemoryPlacedBlockRepository();
    public final BlockPersistenceCoordinator coordinator;
    public final BlockTrackerService service;

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();

    public BlockTrackerFixture() {
        coordinator = new BlockPersistenceCoordinator(repository, cache, executor);
        service = new BlockTrackerServiceImpl(cache, coordinator);
        service.registerWorld(WORLD, WORLD_ID);
    }

    /** Waits behind all queued loads and saves; rethrows if the pass could not persist everything. */
    public void settle() {
        coordinator.saveAllBlocking();
    }

    @Override
    public void close() throws InterruptedException {
        executor.shutdownNow();
        assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
    }
}
