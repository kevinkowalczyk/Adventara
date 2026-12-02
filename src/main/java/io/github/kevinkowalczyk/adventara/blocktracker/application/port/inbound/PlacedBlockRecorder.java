package io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound;

import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;

import java.util.Collection;

/** Records player-caused block changes. */
public interface PlacedBlockRecorder {

    /** Marks the block as placed by a player. */
    void placed(BlockPosition position);

    /**
     * Removes the marker of a broken block.
     *
     * @return the classification before removal; only {@link BlockPlacementStatus#NATURAL}
     *         may grant natural-block rewards
     */
    BlockPlacementStatus broken(BlockPosition position);

    /**
     * Moves the markers of blocks pushed or pulled by one offset. Natural blocks are left alone.
     * Nothing changes while the marker of any source block is still unknown.
     *
     * @return false if the move has to be deferred because a source marker is unknown
     */
    boolean moved(Collection<BlockPosition> sources, int dx, int dy, int dz);
}
