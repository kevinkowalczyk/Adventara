package de.htwsaar.stl.adventara.blocktracker.bukkit;

import de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus;
import de.htwsaar.stl.adventara.blocktracker.domain.BlockPosition;
import de.htwsaar.stl.adventara.blocktracker.infrastructure.cache.PlacedBlockCache;
import de.htwsaar.stl.adventara.blocktracker.infrastructure.persistence.BlockPersistenceCoordinator;
import de.htwsaar.stl.adventara.shared.domain.ChunkKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BlockTrackerServiceImpl implements BlockTrackerService {

    private final PlacedBlockCache cache;
    private final BlockPersistenceCoordinator persistenceCoordinator;

    @Override
    public void addBlock(UUID worldUuid, int chunkX, int chunkZ, int x, int y, int z) {
        BlockPosition position = new BlockPosition(worldUuid, x, y, z);

        cache.addBlock(worldUuid, position.chunkKey(), position.localIndex());
        persistenceCoordinator.loadChunk(worldUuid, position.chunkKey());
    }

    @Override
    public BlockPlacementStatus removeBlock(UUID worldUuid, int chunkX, int chunkZ, int x, int y, int z) {
        BlockPosition position = new BlockPosition(worldUuid, x, y, z);

        BlockPlacementStatus previous = cache.removeBlock(worldUuid, position.chunkKey(), position.localIndex());
        persistenceCoordinator.loadChunk(worldUuid, position.chunkKey());
        return previous;
    }

    @Override
    public BlockPlacementStatus getPlacementStatus(UUID worldUuid, int chunkX, int chunkZ, int x, int y, int z) {
        BlockPosition position = new BlockPosition(worldUuid, x, y, z);

        BlockPlacementStatus status = cache.getPlacementStatus(worldUuid, position.chunkKey(), position.localIndex());
        if (status == BlockPlacementStatus.UNKNOWN) {
            persistenceCoordinator.loadChunk(worldUuid, position.chunkKey());
            return cache.getPlacementStatus(worldUuid, position.chunkKey(), position.localIndex());
        }
        return status;
    }

    @Override
    public void loadChunk(UUID worldUuid, int chunkX, int chunkZ) {
        persistenceCoordinator.loadChunk(worldUuid, ChunkKeys.of(chunkX, chunkZ));
    }

    @Override
    public void initializeEmptyChunk(UUID worldUuid, int chunkX, int chunkZ) {
        cache.initializeEmptyChunk(worldUuid, ChunkKeys.of(chunkX, chunkZ));
    }

    @Override
    public void unloadChunk(UUID worldUuid, int chunkX, int chunkZ) {
        persistenceCoordinator.unloadChunk(worldUuid, ChunkKeys.of(chunkX, chunkZ));
    }

    @Override
    public void saveAll() {
        persistenceCoordinator.saveAll();
    }
}
