package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.blocktracker.application.port.inbound.PlacedBlockQuery;
import de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus;
import de.htwsaar.stl.adventara.blocktracker.domain.BlockPosition;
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
