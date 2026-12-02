package io.github.kevinkowalczyk.adventara.encounters.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.Material;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class SurfaceEncounterSpawnLocationStrategyTest extends MockBukkitTestBase {
    private final SurfaceEncounterSpawnLocationStrategy strategy = new SurfaceEncounterSpawnLocationStrategy();

    @Disabled("MockBukkit: BlockMock#isPassable is unimplemented")
    @Test
    void resolveUsesExactCoordinatesAndPlacesEntityAboveSafeSurface() {
        var world = server.addSimpleWorld("world");
        var location = strategy.resolve(world, new EncounterCenter(2.25, -3.75)).orElseThrow();

        assertThat(location.getWorld()).isSameAs(world);
        assertThat(location.getX()).isEqualTo(2.25);
        assertThat(location.getZ()).isEqualTo(-3.75);
        assertThat(location.getY()).isEqualTo(world.getHighestBlockYAt(2, -4,
                org.bukkit.HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1);
    }

    @Test
    void resolveRejectsDamagingGroundAndLiquidAsSurface() {
        var world = server.addSimpleWorld("world");
        world.getBlockAt(0, 4, 0).setType(Material.MAGMA_BLOCK);
        assertThat(strategy.resolve(world, new EncounterCenter(0, 0))).isEmpty();

        world.getBlockAt(0, 4, 0).setType(Material.STONE);
        world.getBlockAt(0, 5, 0).setType(Material.WATER);
        assertThat(strategy.resolve(world, new EncounterCenter(0, 0))).isEmpty();
    }

    @Disabled("MockBukkit: BlockMock#isPassable is unimplemented")
    @Test
    void resolveRejectsBlockedHeadroom() {
        var world = server.addSimpleWorld("world");
        world.getBlockAt(0, 6, 0).setType(Material.OAK_LEAVES);

        assertThat(strategy.resolve(world, new EncounterCenter(0, 0))).isEmpty();
    }
}
