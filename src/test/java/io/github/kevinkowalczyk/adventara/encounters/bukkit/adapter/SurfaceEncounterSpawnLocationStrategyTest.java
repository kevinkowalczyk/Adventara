package io.github.kevinkowalczyk.adventara.encounters.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.AdventaraWorldMock;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.Material;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SurfaceEncounterSpawnLocationStrategyTest extends MockBukkitTestBase {
    private final SurfaceEncounterSpawnLocationStrategy strategy = new SurfaceEncounterSpawnLocationStrategy();

    @Nested
    class Resolve {

        @Test
        void usesExactCoordinatesAndPlacesEntityAboveSafeSurface() {
            // Arrange
            var world = AdventaraWorldMock.addTo(server, "world");

            // Act
            var location = strategy.resolve(world, new EncounterCenter(2.25, -3.75)).orElseThrow();

            // Assert
            assertThat(location.getWorld()).isSameAs(world);
            assertThat(location.getX()).isEqualTo(2.25);
            assertThat(location.getZ()).isEqualTo(-3.75);
            assertThat(location.getY()).isEqualTo(world.getHighestBlockYAt(2, -4,
                    org.bukkit.HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1);
        }

        @Test
        void rejectsDamagingGroundAndLiquidAsSurface() {
            // Arrange
            var world = AdventaraWorldMock.addTo(server, "world");
            world.getBlockAt(0, 4, 0).setType(Material.MAGMA_BLOCK);

            // Act
            var onMagma = strategy.resolve(world, new EncounterCenter(0, 0));
            world.getBlockAt(0, 4, 0).setType(Material.STONE);
            world.getBlockAt(0, 5, 0).setType(Material.WATER);
            var underWater = strategy.resolve(world, new EncounterCenter(0, 0));

            // Assert
            assertThat(onMagma).isEmpty();
            assertThat(underWater).isEmpty();
        }

        @Test
        void rejectsBlockedHeadroom() {
            // Arrange
            var world = AdventaraWorldMock.addTo(server, "world");
            world.getBlockAt(0, 6, 0).setType(Material.OAK_LEAVES);

            // Act
            var resolved = strategy.resolve(world, new EncounterCenter(0, 0));

            // Assert
            assertThat(resolved).isEmpty();
        }
    }
}
