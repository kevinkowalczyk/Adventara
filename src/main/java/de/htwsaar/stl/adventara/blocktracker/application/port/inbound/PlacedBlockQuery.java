package de.htwsaar.stl.adventara.blocktracker.application.port.inbound;

import de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus;
import de.htwsaar.stl.adventara.blocktracker.domain.BlockPosition;

/** Read access to the placed-block markers. */
public interface PlacedBlockQuery {

    /**
     * Classifies a block. {@link BlockPlacementStatus#UNKNOWN} means the stored markers of its chunk
     * are still being loaded; it must not be treated as natural.
     */
    BlockPlacementStatus statusAt(BlockPosition position);
}
