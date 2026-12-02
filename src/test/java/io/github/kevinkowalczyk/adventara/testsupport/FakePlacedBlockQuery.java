package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.PlacedBlockQuery;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import java.util.HashSet;
import java.util.Set;

/** In-memory natural/placed block classification for tree-felling tests. */
public final class FakePlacedBlockQuery implements PlacedBlockQuery {
    private final Set<BlockPosition> placed = new HashSet<>();

    public void markPlaced(BlockPosition position) {
        placed.add(position);
    }

    @Override
    public BlockPlacementStatus statusAt(BlockPosition position) {
        return placed.contains(position)
                ? BlockPlacementStatus.PLACED : BlockPlacementStatus.NATURAL;
    }
}
