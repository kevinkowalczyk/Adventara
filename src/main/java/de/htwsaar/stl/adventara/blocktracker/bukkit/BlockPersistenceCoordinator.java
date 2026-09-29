package de.htwsaar.stl.adventara.blocktracker.bukkit;

import de.htwsaar.stl.adventara.blocktracker.infrastructure.cache.PlacedBlockCache;
import de.htwsaar.stl.adventara.blocktracker.infrastructure.persistence.BlockTrackerRepository;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class BlockPersistenceCoordinator {

    private final JavaPlugin plugin;
    private final BlockTrackerRepository repository;
    private final PlacedBlockCache cache;

    /** Not blocking: Snapshot sync from Main-Thread, write async. */
    public void saveAll() {
        Bukkit.getScheduler().runTask(plugin, () -> {
            Map<Integer, Map<Long, IntSet>> snapshot = snapshotDirty();

            if (!snapshot.isEmpty()) {
                Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> persist(snapshot));
            }
        });
    }

    /** Blocking: for Shutdown. Needs to be run from Main-Thread. */
    public void saveAllBlocking() {
        persist(snapshotDirty());
    }

    /** Saves and removes a Chunk, e. g at Unload. Needs to be run from Main-Thread. */
    public void saveAndForget(int worldId, long chunkKey, IntSet blocks) {
        if (blocks == null) {
            return;
        }

        if (blocks.isEmpty()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin,
                    () -> repository.delete(worldId, chunkKey)
            );
            return;
        }

        IntSet snapshot = new IntOpenHashSet(blocks);
        Bukkit.getScheduler().runTaskAsynchronously(plugin,
                () -> repository.save(worldId, chunkKey, snapshot));
    }

    /** Needs to be run from Main-Thread. */
    private Map<Integer, Map<Long, IntSet>> snapshotDirty() {
        Map<Integer, Map<Long, IntSet>> snapshot = new HashMap<>();

        for (int worldId : new ArrayList<>(cache.dirtyWorldIds())) {
            LongSet toSave = cache.takeDirty(worldId);
            if (toSave.isEmpty()) {
                continue;
            }

            Map<Long, IntSet> chunkSnapshot = new HashMap<>();
            for (long chunkKey : toSave) {
                IntSet blocks = cache.getBlocks(worldId, chunkKey);
                if (blocks != null) {
                    chunkSnapshot.put(chunkKey, new IntOpenHashSet(blocks));
                }
            }

            if (!chunkSnapshot.isEmpty()) {
                snapshot.put(worldId, chunkSnapshot);
            }
        }

        return snapshot;
    }

    private void persist(Map<Integer, Map<Long, IntSet>> snapshot) {
        for (Map.Entry<Integer, Map<Long, IntSet>> worldEntry : snapshot.entrySet()) {
            int worldId = worldEntry.getKey();

            for (Map.Entry<Long, IntSet> chunkEntry : worldEntry.getValue().entrySet()) {
                long chunkKey = chunkEntry.getKey();
                IntSet blocks = chunkEntry.getValue();

                if (blocks.isEmpty()) {
                    repository.delete(worldId, chunkKey);
                } else {
                    repository.save(worldId, chunkEntry.getKey(), chunkEntry.getValue());
                }
            }
        }
    }
}