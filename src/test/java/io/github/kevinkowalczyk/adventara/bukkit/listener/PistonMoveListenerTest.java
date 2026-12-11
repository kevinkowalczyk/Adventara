package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.blocktracker.application.service.PlacedBlockTrackingService;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.cache.PlacedBlockCache;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingPlacedBlockSync;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PistonMoveListenerTest extends MockBukkitTestBase {

    @Nested
    class Extension {

        @Test
        void movesOnlyPlacedBlocksAndSkipsNaturalBlocks() {
            // Arrange
            var world = server.addSimpleWorld("world");
            var tracking = tracking();
            tracking.chunkLoaded(WorldId.of(world.getUID()), 0, 0, true);
            tracking.placed(position(world, 2, 70, 3));
            var piston = world.getBlockAt(0, 70, 3);
            var placedBlock = world.getBlockAt(2, 70, 3);
            var naturalBlock = world.getBlockAt(1, 70, 3);
            piston.setType(Material.PISTON);
            placedBlock.setType(Material.STONE);
            naturalBlock.setType(Material.DIRT);
            server.getPluginManager().registerEvents(new PistonMoveListener(tracking), plugin);

            // Act
            var event = new BlockPistonExtendEvent(piston, List.of(naturalBlock, placedBlock), BlockFace.EAST);
            server.getPluginManager().callEvent(event);

            // Assert
            assertThat(event.isCancelled()).isFalse();
            assertThat(tracking.statusAt(position(world, 3, 70, 3))).isEqualTo(BlockPlacementStatus.PLACED);
            assertThat(tracking.statusAt(position(world, 2, 70, 3))).isEqualTo(BlockPlacementStatus.NATURAL);
            assertThat(tracking.statusAt(position(world, 1, 70, 3))).isEqualTo(BlockPlacementStatus.NATURAL);
        }

        @Test
        void cancelsBeforeMovingAnythingWhenASourceChunkIsUnknown() {
            // Arrange
            var world = server.addSimpleWorld("world");
            var tracking = tracking();
            tracking.chunkLoaded(WorldId.of(world.getUID()), 0, 0, true);
            tracking.placed(position(world, 4, 70, 4));
            var piston = world.getBlockAt(3, 70, 4);
            var known = world.getBlockAt(4, 70, 4);
            var unknown = world.getBlockAt(64, 70, 4);
            piston.setType(Material.PISTON);
            known.setType(Material.STONE);
            unknown.setType(Material.DIRT);
            server.getPluginManager().registerEvents(new PistonMoveListener(tracking), plugin);

            // Act
            var event = new BlockPistonExtendEvent(piston, List.of(known, unknown), BlockFace.EAST);
            server.getPluginManager().callEvent(event);

            // Assert
            assertThat(event.isCancelled()).isTrue();
            assertThat(tracking.statusAt(position(world, 4, 70, 4))).isEqualTo(BlockPlacementStatus.PLACED);
            assertThat(tracking.statusAt(position(world, 5, 70, 4))).isEqualTo(BlockPlacementStatus.NATURAL);
        }

        @Test
        void keepsAMarkerThatIsAlsoTheDestinationOfAnotherBlockInAChain() {
            // Arrange
            var world = server.addSimpleWorld("world");
            var tracking = tracking();
            tracking.chunkLoaded(WorldId.of(world.getUID()), 0, 0, true);
            tracking.placed(position(world, 0, 70, 0));
            tracking.placed(position(world, 1, 70, 0));
            var piston = world.getBlockAt(-1, 70, 0);
            var first = world.getBlockAt(0, 70, 0);
            var second = world.getBlockAt(1, 70, 0);
            piston.setType(Material.PISTON);
            first.setType(Material.STONE);
            second.setType(Material.STONE);
            server.getPluginManager().registerEvents(new PistonMoveListener(tracking), plugin);

            // Act
            var event = new BlockPistonExtendEvent(piston, List.of(first, second), BlockFace.EAST);
            server.getPluginManager().callEvent(event);

            // Assert
            assertThat(event.isCancelled()).isFalse();
            assertThat(tracking.statusAt(position(world, 0, 70, 0))).isEqualTo(BlockPlacementStatus.NATURAL);
            assertThat(tracking.statusAt(position(world, 1, 70, 0))).isEqualTo(BlockPlacementStatus.PLACED);
            assertThat(tracking.statusAt(position(world, 2, 70, 0))).isEqualTo(BlockPlacementStatus.PLACED);
        }
    }

    @Nested
    class Retraction {

        @Test
        void movesThePlacedMarkerAcrossAChunkBoundary() {
            // Arrange
            var world = server.addSimpleWorld("world");
            var tracking = tracking();
            tracking.chunkLoaded(WorldId.of(world.getUID()), 0, 0, true);
            tracking.chunkLoaded(WorldId.of(world.getUID()), 1, 0, true);
            tracking.placed(position(world, 15, 70, 0));
            var piston = world.getBlockAt(14, 70, 0);
            var block = world.getBlockAt(15, 70, 0);
            piston.setType(Material.STICKY_PISTON);
            block.setType(Material.STONE);
            server.getPluginManager().registerEvents(new PistonMoveListener(tracking), plugin);

            // Act
            var event = new BlockPistonRetractEvent(piston, List.of(block), BlockFace.EAST);
            server.getPluginManager().callEvent(event);

            // Assert
            assertThat(event.isCancelled()).isFalse();
            assertThat(tracking.statusAt(position(world, 15, 70, 0))).isEqualTo(BlockPlacementStatus.NATURAL);
            assertThat(tracking.statusAt(position(world, 16, 70, 0))).isEqualTo(BlockPlacementStatus.PLACED);
        }
    }

    private PlacedBlockTrackingService tracking() {
        return new PlacedBlockTrackingService(new PlacedBlockCache(), new RecordingPlacedBlockSync());
    }

    private static BlockPosition position(org.bukkit.World world, int x, int y, int z) {
        return new BlockPosition(WorldId.of(world.getUID()), x, y, z);
    }
}
