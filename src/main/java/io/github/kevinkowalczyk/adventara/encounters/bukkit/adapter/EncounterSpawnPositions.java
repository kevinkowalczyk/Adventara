package io.github.kevinkowalczyk.adventara.encounters.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

/** Selects horizontal positions uniformly over the configured disk, independently of terrain. */
@Component
public class EncounterSpawnPositions {
    public EncounterCenter select(EncounterSpawn spawn) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double angle = random.nextDouble() * Math.TAU;
        double distance = Math.sqrt(random.nextDouble()) * spawn.radius();
        return new EncounterCenter(spawn.center().x() + Math.cos(angle) * distance,
                spawn.center().z() + Math.sin(angle) * distance);
    }
}
