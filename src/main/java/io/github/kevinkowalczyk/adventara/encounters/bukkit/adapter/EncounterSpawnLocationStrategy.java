package io.github.kevinkowalczyk.adventara.encounters.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.World;

/** Determines terrain suitability without loading chunks, scheduling tasks or spawning entities. */
public interface EncounterSpawnLocationStrategy {

    /**
     * Resolves a suitable height within the selected column. The caller must validate coordinates,
     * load its chunk and execute this method in that chunk's owning region.
     * Implementations must keep the supplied world and exact X/Z coordinates; choosing another
     * column would require a new chunk load and region dispatch by the spawn adapter.
     *
     * @param world the loaded encounter world
     * @param point the horizontal candidate inside the configured spawn radius
     * @return a suitable location, or empty when the adapter should try another candidate
     */
    Optional<Location> resolve(World world, EncounterCenter point);
}
