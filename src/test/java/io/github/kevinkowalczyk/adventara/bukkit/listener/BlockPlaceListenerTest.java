package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.PlacedBlockRecorder;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockPlaceEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BlockPlaceListenerTest {

    private static final WorldId WORLD_ID = WorldId.of(UUID.fromString("034e11d3-26a4-4ef2-b3b1-92cc70ab1891"));

    @Mock
    private PlacedBlockRecorder placedBlocks;

    @Mock
    private BlockPlaceEvent event;

    @Mock
    private Block block;

    @Mock
    private World world;

    private BlockPlaceListener listener;

    @BeforeEach
    void setUp() {
        listener = new BlockPlaceListener(placedBlocks);
        when(event.getBlock()).thenReturn(block);
    }

    @Nested
    class OnBlockPlaced {

        @ParameterizedTest(name = "does not track placed crop {0}")
        @EnumSource(value = Material.class, names = {"WHEAT", "CARROTS", "POTATOES", "BEETROOTS", "NETHER_WART"})
        void doesNotTrackCrops(Material crop) {
            // Arrange
            when(block.getType()).thenReturn(crop);

            // Act
            listener.onBlockPlaced(event);

            // Assert
            assertThat(mockingDetails(placedBlocks).getInvocations())
                    .as("placing a crop should not add it to the player-placed block tracker")
                    .isEmpty();
        }

        @ParameterizedTest(name = "tracks ordinary placed block {0}")
        @EnumSource(value = Material.class, names = {"STONE", "OAK_LOG"})
        void continuesTrackingOrdinaryBlocks(Material material) {
            // Arrange
            when(block.getType()).thenReturn(material);
            when(block.getWorld()).thenReturn(world);
            when(world.getUID()).thenReturn(WORLD_ID.value());
            when(block.getX()).thenReturn(-17);
            when(block.getY()).thenReturn(64);
            when(block.getZ()).thenReturn(31);

            // Act
            listener.onBlockPlaced(event);

            // Assert
            verify(placedBlocks).placed(new BlockPosition(WORLD_ID, -17, 64, 31));
            verifyNoMoreInteractions(placedBlocks);
        }
    }
}
