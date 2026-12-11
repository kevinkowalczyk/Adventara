package io.github.kevinkowalczyk.adventara.exploration.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.exploration.bukkit.adapter.StructureMapper;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingLoadedStructureIndex;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingStructureDiscoveryRecorder;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.Location;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExplorationListenerMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class PlayerMove {

        @Test
        void blockChangingMovementReportsPlainDestinationAndOwningChunk() {
            // Arrange
            var world = server.addSimpleWorld("world");
            var player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            var recorder = new RecordingStructureDiscoveryRecorder();
            server.getPluginManager().registerEvents(new PlayerMoveListener(recorder), plugin);
            Location from = new Location(world, 0.2, 64, 0.2);
            Location to = new Location(world, 18.4, 70, -17.2);

            // Act
            server.getPluginManager().callEvent(new PlayerMoveEvent(player, from, to));

            // Assert
            assertThat(recorder.positions()).containsExactly(new RecordingStructureDiscoveryRecorder.Position(
                    player.getUniqueId(), WorldId.of(world.getUID()), 1, -2, 18.4, 70, -17.2));
        }

        @Test
        void movementWithinTheSameBlockDoesNotStartStructureDiscovery() {
            // Arrange
            var world = server.addSimpleWorld("world");
            var player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            var recorder = new RecordingStructureDiscoveryRecorder();
            server.getPluginManager().registerEvents(new PlayerMoveListener(recorder), plugin);

            // Act
            server.getPluginManager().callEvent(new PlayerMoveEvent(player,
                    new Location(world, 0.2, 64.1, 0.3),
                    new Location(world, 0.8, 64.9, 0.7)));

            // Assert
            assertThat(recorder.positions()).isEmpty();
        }
    }

    @Nested
    class ChunkUnload {

        @Test
        void removesTheStructureChunkFromTheLoadedIndex() {
            // Arrange
            var world = server.addSimpleWorld("world");
            var chunk = world.getChunkAt(2, -4);
            var index = new RecordingLoadedStructureIndex();
            server.getPluginManager().registerEvents(new StructureListener(index, new StructureMapper()), plugin);

            // Act
            server.getPluginManager().callEvent(new ChunkUnloadEvent(chunk));

            // Assert
            assertThat(index.unloads()).containsExactly(
                    new RecordingLoadedStructureIndex.ChunkUnload(WorldId.of(world.getUID()), 2, -4));
        }
    }
}
