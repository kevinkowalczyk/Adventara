package de.htwsaar.stl.adventara.bukkit.listener;

import de.htwsaar.stl.adventara.blocktracker.application.service.PlacedBlockTrackingService;
import de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus;
import de.htwsaar.stl.adventara.blocktracker.domain.BlockPosition;
import de.htwsaar.stl.adventara.blocktracker.infrastructure.cache.PlacedBlockCache;
import de.htwsaar.stl.adventara.testsupport.RecordingPlacedBlockSync;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus.NATURAL;
import static de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus.PLACED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PistonMoveListenerTest {

    private static final UUID WORLD = UUID.fromString("5d4a7e0c-7b0f-4e13-9a39-3f6f0c8f9d11");

    private final PlacedBlockCache cache = new PlacedBlockCache();
    private final PlacedBlockTrackingService tracking =
            new PlacedBlockTrackingService(cache, new RecordingPlacedBlockSync());
    private final PistonMoveListener listener = new PistonMoveListener(tracking);
    private final World world = mock(World.class);

    @Test
    void onPistonExtend_ShouldMoveOnlyPlacedBlocksAndSkipNaturalOnes() {
        // Arrange
        tracking.chunkLoaded(WORLD, 0, 0, true);
        tracking.placed(new BlockPosition(WORLD, 2, 70, 3));
        var event = extendEvent(BlockFace.EAST, block(1, 70, 3), block(2, 70, 3));

        // Act
        listener.onPistonExtend(event);

        // Assert
        verify(event, never()).setCancelled(true);
        assertThat(status(3, 70, 3)).as("the destination received the marker").isEqualTo(PLACED);
        assertThat(status(2, 70, 3)).as("the natural block carries no marker onto the vacated position")
                .isEqualTo(NATURAL);
        assertThat(status(1, 70, 3)).isEqualTo(NATURAL);
    }

    @Test
    void onPistonExtend_ShouldCancelWithoutAnyChangeWhenASourceMarkerIsUnknown() {
        // Arrange
        tracking.chunkLoaded(WORLD, 0, 0, true);
        tracking.placed(new BlockPosition(WORLD, 4, 70, 4));
        var event = extendEvent(BlockFace.EAST, block(4, 70, 4), block(64, 70, 4));

        // Act
        listener.onPistonExtend(event);

        // Assert
        verify(event).setCancelled(true);
        assertThat(status(4, 70, 4)).as("a placed block must not move partially").isEqualTo(PLACED);
        assertThat(status(5, 70, 4)).isEqualTo(NATURAL);
    }

    @Test
    void onPistonRetract_ShouldMovePlacedBlocksAcrossAChunkBoundary() {
        // Arrange
        tracking.chunkLoaded(WORLD, 0, 0, true);
        tracking.chunkLoaded(WORLD, 1, 0, true);
        tracking.placed(new BlockPosition(WORLD, 15, 70, 0));
        var event = retractEvent(BlockFace.EAST, block(15, 70, 0));

        // Act
        listener.onPistonRetract(event);

        // Assert
        verify(event, never()).setCancelled(true);
        assertThat(status(15, 70, 0)).isEqualTo(NATURAL);
        assertThat(status(16, 70, 0)).isEqualTo(PLACED);
    }

    @Test
    void onPistonExtend_ShouldKeepAMarkerThatIsAlsoTheDestinationOfAnotherBlockInAChain() {
        // Arrange
        tracking.chunkLoaded(WORLD, 0, 0, true);
        tracking.placed(new BlockPosition(WORLD, 0, 70, 0));
        tracking.placed(new BlockPosition(WORLD, 1, 70, 0));
        var event = extendEvent(BlockFace.EAST, block(0, 70, 0), block(1, 70, 0));

        // Act
        listener.onPistonExtend(event);

        // Assert
        assertThat(status(0, 70, 0)).isEqualTo(NATURAL);
        assertThat(status(1, 70, 0)).as("removals run before additions").isEqualTo(PLACED);
        assertThat(status(2, 70, 0)).isEqualTo(PLACED);
    }

    private BlockPlacementStatus status(int x, int y, int z) {
        return tracking.statusAt(new BlockPosition(WORLD, x, y, z));
    }

    private BlockPistonExtendEvent extendEvent(BlockFace direction, Block... blocks) {
        var event = mock(BlockPistonExtendEvent.class);
        when(event.getBlocks()).thenReturn(List.of(blocks));
        when(event.getDirection()).thenReturn(direction);
        return event;
    }

    private BlockPistonRetractEvent retractEvent(BlockFace direction, Block... blocks) {
        var event = mock(BlockPistonRetractEvent.class);
        when(event.getBlocks()).thenReturn(List.of(blocks));
        when(event.getDirection()).thenReturn(direction);
        return event;
    }

    private Block block(int x, int y, int z) {
        Block block = mock(Block.class);
        when(world.getUID()).thenReturn(WORLD);
        when(block.getWorld()).thenReturn(world);
        when(block.getX()).thenReturn(x);
        when(block.getY()).thenReturn(y);
        when(block.getZ()).thenReturn(z);
        when(block.getRelative(any(BlockFace.class))).thenAnswer(invocation -> {
            BlockFace face = invocation.getArgument(0);
            return block(x + face.getModX(), y + face.getModY(), z + face.getModZ());
        });
        return block;
    }
}
