package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.mapper;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.Encounter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterEnemy;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterWave;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.WaveConfig;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaCatalog;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EncounterMapper implements Function<EncounterConfig, Encounter> {

    private final AreaCatalog areas;

    /**
     * Converts a validated configuration into immutable, typed domain records.
     *
     * @param config raw definition accepted by EncounterValidator
     * @return domain definition with waves in YAML order and omitted delays set to zero
     */
    @Override
    public Encounter apply(EncounterConfig config) {
        var spawn = config.getSpawn();
        var area = areas.get(spawn.getArea());
        return new Encounter(EncounterId.of(config.getId()),
                new EncounterSpawn(area.world(), new EncounterCenter(area.centerX(), area.centerZ()),
                        spawn.getRadius() == null ? area.radius() : spawn.getRadius()),
                config.getWaves().stream().map(this::mapWave).toList(),
                config.getTimeoutSeconds());
    }

    private EncounterWave mapWave(WaveConfig config) {
        return new EncounterWave(config.getDelaySeconds() == null ? 0 : config.getDelaySeconds(),
                config.getEnemies().stream().map(enemy -> new EncounterEnemy(
                        new EnemyKey(enemy.getTarget()), enemy.getAmount())).toList());
    }
}
