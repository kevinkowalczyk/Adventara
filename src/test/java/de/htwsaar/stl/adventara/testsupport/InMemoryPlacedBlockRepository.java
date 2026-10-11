package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.blocktracker.infrastructure.persistence.BlockTrackerRepository;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Map-backed placed-block rows with switchable save failures and an observable load hook. */
public final class InMemoryPlacedBlockRepository implements BlockTrackerRepository {

    private record Row(int worldId, long chunkKey) {}

    private final Map<Row, IntSet> rows = new ConcurrentHashMap<>();
    private final AtomicInteger finds = new AtomicInteger();
    private volatile boolean failSaves;
    private volatile Runnable beforeFind = () -> { };

    /** Seeds a stored row as if an earlier session had persisted it. */
    public void givenRow(int worldId, long chunkKey, int... blocks) {
        rows.put(new Row(worldId, chunkKey), new IntOpenHashSet(blocks));
    }

    public Optional<IntSet> row(int worldId, long chunkKey) {
        return Optional.ofNullable(rows.get(new Row(worldId, chunkKey))).map(IntOpenHashSet::new);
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
    public Optional<IntSet> find(int worldId, long chunkKey) {
        finds.incrementAndGet();
        beforeFind.run();
        return row(worldId, chunkKey);
    }

    @Override
    public void save(int worldId, long chunkKey, IntSet blocks) {
        if (failSaves) {
            throw new IllegalStateException("database unavailable");
        }
        rows.put(new Row(worldId, chunkKey), new IntOpenHashSet(blocks));
    }

    @Override
    public void delete(int worldId, long chunkKey) {
        if (failSaves) {
            throw new IllegalStateException("database unavailable");
        }
        rows.remove(new Row(worldId, chunkKey));
    }
}
