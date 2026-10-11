package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.blocktracker.infrastructure.persistence.PlacedBlockRepository;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Map-backed placed-block rows with switchable save failures and an observable load hook. */
public final class InMemoryPlacedBlockRepository implements PlacedBlockRepository {

    private record Row(UUID world, long chunkKey) {}

    private final Map<Row, IntSet> rows = new ConcurrentHashMap<>();
    private final AtomicInteger finds = new AtomicInteger();
    private volatile boolean failSaves;
    private volatile Runnable beforeFind = () -> { };

    /** Seeds a stored row as if an earlier session had persisted it. */
    public void givenRow(UUID world, long chunkKey, int... blocks) {
        rows.put(new Row(world, chunkKey), new IntOpenHashSet(blocks));
    }

    public Optional<IntSet> row(UUID world, long chunkKey) {
        return Optional.ofNullable(rows.get(new Row(world, chunkKey))).map(IntOpenHashSet::new);
    }

    public int findCount() {
        return finds.get();
    }

    public void failSaves(boolean fail) {
        this.failSaves = fail;
    }

    /** Runs on the persistence executor before each lookup; may block to hold a load open. */
    public void beforeFind(Runnable hook) {
        this.beforeFind = hook;
    }

    @Override
    public Optional<IntSet> find(UUID world, long chunkKey) {
        finds.incrementAndGet();
        beforeFind.run();
        return row(world, chunkKey);
    }

    @Override
    public void save(UUID world, long chunkKey, IntSet blocks) {
        if (failSaves) {
            throw new IllegalStateException("database unavailable");
        }
        rows.put(new Row(world, chunkKey), new IntOpenHashSet(blocks));
    }

    @Override
    public void delete(UUID world, long chunkKey) {
        if (failSaves) {
            throw new IllegalStateException("database unavailable");
        }
        rows.remove(new Row(world, chunkKey));
    }
}
