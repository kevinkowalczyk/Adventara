package de.htwsaar.stl.adventara.bukkit.listener;

import de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus;
import de.htwsaar.stl.adventara.testsupport.BlockTrackerFixture;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus.NATURAL;
import static de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus.PLACED;
import static de.htwsaar.stl.adventara.testsupport.BlockTrackerFixture.WORLD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PistonMoveListenerTest {

    private final BlockTrackerFixture tracker = new BlockTrackerFixture();
    private final PistonMoveListener listener = new PistonMoveListener(tracker.service);
    private final World world = mock(World.class);

    @AfterEach
    void tearDown() throws InterruptedException {
        tracker.close();
    }

    @Test
    void onPistonExtend_ShouldMoveOnlyPlacedBlocksAndSkipNaturalOnes() {
        // Arrange
        tracker.service.initializeEmptyChunk(WORLD, 0, 0);
        tracker.service.addBlock(WORLD, 0, 0, 2, 70, 3);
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
        tracker.service.initializeEmptyChunk(WORLD, 0, 0);
        tracker.service.addBlock(WORLD, 0, 0, 4, 70, 4);
        var event = extendEvent(BlockFace.EAST, block(4, 70, 4), block(64, 70, 4));
        CountDownLatch finishLoad = new CountDownLatch(1);
        tracker.repository.beforeFind(() -> awaitQuietly(finishLoad));

        // Act
        listener.onPistonExtend(event);
        finishLoad.countDown();

        // Assert
        verify(event).setCancelled(true);
        assertThat(status(4, 70, 4)).as("a placed block must not move partially").isEqualTo(PLACED);
        assertThat(status(5, 70, 4)).isEqualTo(NATURAL);
    }

    @Test
    void onPistonRetract_ShouldMovePlacedBlocksAcrossAChunkBoundary() {
        // Arrange
        tracker.service.initializeEmptyChunk(WORLD, 0, 0);
        tracker.service.initializeEmptyChunk(WORLD, 1, 0);
        tracker.service.addBlock(WORLD, 0, 0, 15, 70, 0);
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
        tracker.service.initializeEmptyChunk(WORLD, 0, 0);
        tracker.service.addBlock(WORLD, 0, 0, 0, 70, 0);
        tracker.service.addBlock(WORLD, 0, 0, 1, 70, 0);
        var event = extendEvent(BlockFace.EAST, block(0, 70, 0), block(1, 70, 0));

        // Act
        listener.onPistonExtend(event);

        // Assert
        assertThat(status(0, 70, 0)).isEqualTo(NATURAL);
        assertThat(status(1, 70, 0)).as("removals run before additions").isEqualTo(PLACED);
        assertThat(status(2, 70, 0)).isEqualTo(PLACED);
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            assertThat(latch.await(10, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private BlockPlacementStatus status(int x, int y, int z) {
        return tracker.service.getPlacementStatus(WORLD, x >> 4, z >> 4, x, y, z);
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
        Chunk chunk = mock(Chunk.class);
        when(chunk.getX()).thenReturn(x >> 4);
        when(chunk.getZ()).thenReturn(z >> 4);
        when(world.getUID()).thenReturn(WORLD);
        when(block.getWorld()).thenReturn(world);
        when(block.getChunk()).thenReturn(chunk);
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
