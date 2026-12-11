package io.github.kevinkowalczyk.adventara.blocktracker.application.service;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.outbound.PlacedBlockStore;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.outbound.PlacedBlockSync;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.ChunkTracking;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.PlacedBlockQuery;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.PlacedBlockRecorder;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Tracks which blocks players placed. Every access to a chunk activates it, so a chunk
 * whose stored markers are missing is loaded as soon as gameplay touches it.
 */
@Service
@RequiredArgsConstructor
public class PlacedBlockTrackingService implements PlacedBlockQuery, PlacedBlockRecorder, ChunkTracking {

    private final PlacedBlockStore store;
    private final PlacedBlockSync sync;

    @Override
    public void placed(BlockPosition position) {
        store.add(position);
        activate(position);
    }

    @Override
    public BlockPlacementStatus broken(BlockPosition position) {
        BlockPlacementStatus previous = store.remove(position);
        activate(position);
        return previous;
    }

    @Override
    public BlockPlacementStatus statusAt(BlockPosition position) {
        BlockPlacementStatus status = store.status(position);
        if (status == BlockPlacementStatus.UNKNOWN) {
            activate(position);
            return store.status(position);
        }
        return status;
    }

    @Override
    public boolean moved(Collection<BlockPosition> sources, int dx, int dy, int dz) {
        List<BlockPosition> placed = new ArrayList<>();
        for (BlockPosition source : sources) {
            BlockPlacementStatus status = statusAt(source);
            // Defer the whole movement until every source marker is known.
            if (status == BlockPlacementStatus.UNKNOWN) {
                return false;
            }
            if (status == BlockPlacementStatus.PLACED) {
                placed.add(source);
            }
        }

        // Remove every marker first: a destination may be the source of another block.
        placed.forEach(this::broken);
        placed.forEach(source -> placed(source.offset(dx, dy, dz)));
        return true;
    }

    @Override
    public void chunkLoaded(WorldId world, int chunkX, int chunkZ, boolean newChunk) {
        if (newChunk) {
            store.initializeEmpty(world, chunkX, chunkZ);
        } else if (store.activate(world, chunkX, chunkZ)) {
            sync.requestSync();
        }
    }

    @Override
    public void chunkUnloaded(WorldId world, int chunkX, int chunkZ) {
        store.unload(world, chunkX, chunkZ);
        sync.requestSync();
    }

    private void activate(BlockPosition position) {
        if (store.activate(position.world(), position.chunkX(), position.chunkZ())) {
            sync.requestSync();
        }
    }
}
