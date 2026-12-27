package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EnemyConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.SpawnConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.WaveConfig;
import java.util.List;

public final class EncounterConfigFixture {
    private EncounterConfigFixture() {
    }

    public static EncounterConfig valid() {
        var spawn = new SpawnConfig();
        spawn.setArea("farmer_field");
        spawn.setRadius(20.0);
        var enemy = new EnemyConfig();
        enemy.setTarget("minecraft:zombie");
        enemy.setAmount(8);
        var wave = new WaveConfig();
        wave.setEnemies(List.of(enemy));
        var config = new EncounterConfig();
        config.setId("farmer_rescue");
        config.setSpawn(spawn);
        config.setWaves(List.of(wave));
        config.setTimeoutSeconds(180);
        return config;
    }
}
