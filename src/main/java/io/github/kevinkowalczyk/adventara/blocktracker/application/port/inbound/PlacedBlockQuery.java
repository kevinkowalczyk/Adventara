package io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound;

import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;

/** Read access to the placed-block markers. */
public interface PlacedBlockQuery {

    /**
     * Classifies a block. {@link BlockPlacementStatus#UNKNOWN} means the stored markers of its chunk
     * are still being loaded; it must not be treated as natural.
     */
    BlockPlacementStatus statusAt(BlockPosition position);
}
