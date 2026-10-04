package de.htwsaar.stl.adventara.blocktracker.bukkit;

import de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus;
import de.htwsaar.stl.adventara.blocktracker.infrastructure.cache.PlacedBlockCache;
import de.htwsaar.stl.adventara.blocktracker.infrastructure.persistence.BlockPersistenceCoordinator;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BlockTrackerServiceImpl implements BlockTrackerService {

    private final PlacedBlockCache cache;
    private final BlockPersistenceCoordinator persistenceCoordinator;

    @Override
    public void initialize() {
        for (World world : Bukkit.getWorlds()) {
            UUID worldId = world.getUID();
            for (Chunk chunk : world.getLoadedChunks()) {
                loadChunk(worldId, chunk.getX(), chunk.getZ());
            }
        }
    }

    @Override
    public void addBlock(UUID worldUuid, int chunkX, int chunkZ, int x, int y, int z) {
        int worldId = requireWorldId(worldUuid);
        long chunkKey = PlacedBlockCache.getChunkKey(chunkX, chunkZ);
        int blockIndex = PlacedBlockCache.encode(x & 0xF, y, z & 0xF);

        cache.addBlock(worldId, chunkKey, blockIndex);
        persistenceCoordinator.loadChunk(worldId, chunkKey);
    }

    @Override
    public BlockPlacementStatus removeBlock(UUID worldUuid, int chunkX, int chunkZ, int x, int y, int z) {
        int worldId = requireWorldId(worldUuid);
        long chunkKey = PlacedBlockCache.getChunkKey(chunkX, chunkZ);
        int blockIndex = PlacedBlockCache.encode(x & 0xF, y, z & 0xF);

        BlockPlacementStatus previous = cache.removeBlock(worldId, chunkKey, blockIndex);
        persistenceCoordinator.loadChunk(worldId, chunkKey);
        return previous;
    }

    @Override
    public BlockPlacementStatus getPlacementStatus(UUID worldUuid, int chunkX, int chunkZ, int x, int y, int z) {
        int worldId = requireWorldId(worldUuid);

        long chunkKey = PlacedBlockCache.getChunkKey(chunkX, chunkZ);
        int blockIndex = PlacedBlockCache.encode(x & 0xF, y, z & 0xF);

        BlockPlacementStatus status = cache.getPlacementStatus(worldId, chunkKey, blockIndex);
        if (status == BlockPlacementStatus.UNKNOWN) {
            persistenceCoordinator.loadChunk(worldId, chunkKey);
            return cache.getPlacementStatus(worldId, chunkKey, blockIndex);
        }
        return status;
    }

    @Override
    public void registerWorld(UUID uuid, int worldId) {
        cache.registerWorld(uuid, worldId);
    }

    @Override
    public void loadChunk(UUID worldUuid, int chunkX, int chunkZ) {
        int worldId = requireWorldId(worldUuid);
        long chunkKey = PlacedBlockCache.getChunkKey(chunkX, chunkZ);

        persistenceCoordinator.loadChunk(worldId, chunkKey);
    }

    @Override
    public void initializeEmptyChunk(UUID worldUuid, int chunkX, int chunkZ) {
        cache.initializeEmptyChunk(requireWorldId(worldUuid), PlacedBlockCache.getChunkKey(chunkX, chunkZ));
    }

    @Override
    public void unloadChunk(UUID worldUuid, int chunkX, int chunkZ) {
        persistenceCoordinator.unloadChunk(requireWorldId(worldUuid), PlacedBlockCache.getChunkKey(chunkX, chunkZ));
    }

    @Override
    public void saveAll() {
        persistenceCoordinator.saveAll();
    }

    @Override
    public void saveAllBlocking() {
        persistenceCoordinator.saveAllBlocking();
    }

    private int requireWorldId(UUID worldUuid) {
        Integer worldId = cache.getWorldId(worldUuid);
        if (worldId == null) {
            throw new IllegalStateException("World has not been registered: " + worldUuid);
        }
        return worldId;
    }
}
