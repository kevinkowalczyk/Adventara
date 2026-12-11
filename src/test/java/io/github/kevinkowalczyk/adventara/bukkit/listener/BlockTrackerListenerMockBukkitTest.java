package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.RecordingChunkTracking;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.junit.jupiter.api.Test;

class BlockTrackerListenerMockBukkitTest extends MockBukkitTestBase {
    @Test
    void chunkLifecyclePassesWorldCoordinatesAndNewChunkFlag() {
        // Arrange
        var world = server.addSimpleWorld("world");
        var chunk = world.getChunkAt(-3, 5);
        var tracking = new RecordingChunkTracking();
        server.getPluginManager().registerEvents(new BlockTrackerListener(tracking), plugin);

        // Act
        server.getPluginManager().callEvent(new ChunkLoadEvent(chunk, true));
        server.getPluginManager().callEvent(new ChunkUnloadEvent(chunk));

        // Assert
        assertThat(tracking.loads()).containsExactly(
                new RecordingChunkTracking.ChunkLoad(WorldId.of(world.getUID()), -3, 5, true));
        assertThat(tracking.unloads()).containsExactly(
                new RecordingChunkTracking.ChunkUnload(WorldId.of(world.getUID()), -3, 5));
    }
}
