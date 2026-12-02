package io.github.kevinkowalczyk.adventara.encounters.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import java.util.Optional;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.springframework.stereotype.Component;

/** Finds solid, harmless ground with two clear blocks above it in the caller's owning region. */
@Component
public class SurfaceEncounterSpawnLocationStrategy implements EncounterSpawnLocationStrategy {

    @Override
    public Optional<Location> resolve(World world, EncounterCenter point) {
        Location location = new Location(world, point.x(), 0, point.z());
        int x = location.getBlockX();
        int z = location.getBlockZ();
        int groundY = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        if (groundY < world.getMinHeight() || groundY + 2 >= world.getMaxHeight()) {
            return Optional.empty();
        }
        Block ground = world.getBlockAt(x, groundY, z);
        Block feet = world.getBlockAt(x, groundY + 1, z);
        Block head = world.getBlockAt(x, groundY + 2, z);
        if (!ground.getType().isOccluding() || isHazard(ground.getType())
                || !isClear(feet) || !isClear(head)) {
            return Optional.empty();
        }
        // Preserve exact X/Z instead of snapping outside small configured radii.
        location.setY(groundY + 1);
        return world.getWorldBorder().isInside(location) ? Optional.of(location) : Optional.empty();
    }

    /** Excludes fluids and damaging blocks even when Bukkit considers them passable. */
    private boolean isClear(Block block) {
        return block.isPassable() && !block.isLiquid() && !isHazard(block.getType());
    }

    /** Rejects terrain that could immediately damage or trap a spawned enemy. */
    private boolean isHazard(Material material) {
        return switch (material) {
            case MAGMA_BLOCK, CACTUS, CAMPFIRE, SOUL_CAMPFIRE, POWDER_SNOW,
                    FIRE, SOUL_FIRE, WITHER_ROSE, SWEET_BERRY_BUSH -> true;
            default -> false;
        };
    }
}
