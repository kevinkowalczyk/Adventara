package io.github.kevinkowalczyk.adventara.testsupport.mockbukkit;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.block.BlockMock;
import org.mockbukkit.mockbukkit.world.Coordinate;
import org.mockbukkit.mockbukkit.world.WorldMock;

/**
 * A {@link WorldMock} that fills two MockBukkit 4.117 gaps our adapters rely on:
 * <ul>
 *     <li>{@code Block#isPassable()}: a block is passable when its material is not solid, as for
 *     air, water and flowers; leaves and stone are not passable.</li>
 *     <li>{@code World#getChunkAtAsync(...)}: completes at once with the (always loaded) mock chunk.</li>
 * </ul>
 */
public final class AdventaraWorldMock extends WorldMock {

    private final Map<Coordinate, BlockMock> blocks = new ConcurrentHashMap<>();

    /** Creates a world like {@code server.addSimpleWorld(name)} and adds it to the server. */
    public static AdventaraWorldMock addTo(ServerMock server, String name) {
        AdventaraWorldMock world = new AdventaraWorldMock();
        world.setName(name);
        server.addWorld(world);
        return world;
    }

    @Override
    public BlockMock getBlockAt(Coordinate coordinate) {
        return blocks.computeIfAbsent(coordinate, key -> {
            BlockMock generated = super.getBlockAt(key);
            return new PassableBlockMock(generated.getType(), generated.getLocation());
        });
    }

    @Override
    public CompletableFuture<Chunk> getChunkAtAsync(int x, int z, boolean generate, boolean urgent) {
        return CompletableFuture.completedFuture(getChunkAt(x, z));
    }

    private static final class PassableBlockMock extends BlockMock {

        private PassableBlockMock(Material material, Location location) {
            super(material, location);
        }

        @Override
        public boolean isPassable() {
            return !getType().isSolid();
        }
    }
}
