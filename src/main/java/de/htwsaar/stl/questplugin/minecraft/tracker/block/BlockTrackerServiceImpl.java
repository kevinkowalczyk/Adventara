package de.htwsaar.stl.questplugin.minecraft.tracker.block;

import de.htwsaar.stl.questplugin.minecraft.tracker.block.cache.PlacedBlockCache;
import de.htwsaar.stl.questplugin.minecraft.tracker.block.database.BlockTrackerRepository;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.longs.*;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@DependsOn(value = "worldManager")
@RequiredArgsConstructor
public class BlockTrackerServiceImpl implements BlockTrackerService {

    private final JavaPlugin plugin;
    private final BlockTrackerRepository repository;
    private final PlacedBlockCache cache;
    private final BlockPersistenceCoordinator persistenceCoordinator;

    @PostConstruct
    private void init() {
        for (World world : Bukkit.getWorlds()) {
            UUID worldId = world.getUID();
            for (Chunk chunk : world.getLoadedChunks()) {
                loadChunk(worldId, chunk.getX(), chunk.getZ());
            }
        }
    }

    @PreDestroy
    private void destroy() {
        saveAllBlocking();
    }

    @Override
    public void addBlock(UUID worldUuid, int chunkX, int chunkZ, int x, int y, int z) {
        int worldId = requireWorldId(worldUuid);
        long chunkKey = PlacedBlockCache.getChunkKey(chunkX, chunkZ);
        int blockIndex = PlacedBlockCache.encode(x & 0xF, y, z & 0xF);

        cache.addBlock(worldId, chunkKey, blockIndex);
    }

    @Override
    public boolean removeBlock(UUID worldUuid, int chunkX, int chunkZ, int x, int y, int z) {
        int worldId = requireWorldId(worldUuid);

        long chunkKey = PlacedBlockCache.getChunkKey(chunkX, chunkZ);

        ensureChunkTracked(worldUuid, worldId, chunkX, chunkZ, chunkKey);

        int blockIndex = PlacedBlockCache.encode(x & 0xF, y, z & 0xF);

        return cache.removeBlock(worldId, chunkKey, blockIndex);
    }

    @Override
    public boolean isPlacedBlock(UUID worldUuid, int chunkX, int chunkZ, int x, int y, int z) {
        int worldId = requireWorldId(worldUuid);

        long chunkKey = PlacedBlockCache.getChunkKey(chunkX, chunkZ);
        int blockIndex = PlacedBlockCache.encode(x & 0xF, y, z & 0xF);

        return cache.contains(worldId, chunkKey, blockIndex);
    }

    @Override
    public void registerWorld(UUID uuid, int worldId) {
        cache.registerWorld(uuid, worldId);
    }

    @Override
    public void loadChunk(UUID worldUuid, int chunkX, int chunkZ) {
        int worldId = requireWorldId(worldUuid);
        long chunkKey = PlacedBlockCache.getChunkKey(chunkX, chunkZ);

        // check if chunk is already in cache
        if (cache.isChunkLoaded(worldId, chunkKey)) {
            return;
        }

        // not in cache - mark chunk as being loaded from storage.
        if (!cache.markPendingLoad(worldId, chunkKey)) {
            return;
        }

        // load Chunk from Database
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            IntSet loaded = repository.find(worldId, chunkKey).orElse(null);

            Bukkit.getScheduler().runTask(plugin, () -> {
                // clears the marked load -> chunk is not pending anymore
                cache.clearPendingLoad(worldId, chunkKey);
                if (loaded != null) {
                    cache.mergeLoaded(worldId, chunkKey, loaded);
                }
            });
        });
    }

    @Override
    public void unloadChunk(UUID worldUuid, int chunkX, int chunkZ) {
        int worldId = requireWorldId(worldUuid);

        long chunkKey = PlacedBlockCache.getChunkKey(chunkX, chunkZ);

        IntSet blocks = cache.removeChunk(worldId, chunkKey);
        boolean wasDirty = cache.unmarkDirty(worldId, chunkKey);

        if (wasDirty) {
            persistenceCoordinator.saveAndForget(worldId, chunkKey, blocks);
        }
    }

    @Override
    public void saveAll() {
        persistenceCoordinator.saveAll();
    }

    @Override
    public void saveAllBlocking() {
        persistenceCoordinator.saveAllBlocking();
    }

    private void ensureChunkTracked(UUID worldUuid, int worldId, int chunkX, int chunkZ, long chunkKey) {
        if (cache.isChunkLoaded(worldId, chunkKey) || cache.isPending(worldId, chunkKey)) {
            return;
        }
        loadChunk(worldUuid, chunkX, chunkZ);
    }

    private int requireWorldId(UUID worldUuid) {
        Integer worldId = cache.getWorldId(worldUuid);
        if (worldId == null) {
            throw new IllegalStateException("World has not been registered: " + worldUuid);
        }
        return worldId;
    }
}