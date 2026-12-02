package io.github.kevinkowalczyk.adventara.encounters.bukkit.adapter;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EncounterSpawnPositionsTest {
    private final EncounterSpawnPositions positions = new EncounterSpawnPositions();

    @ParameterizedTest
    @ValueSource(doubles = {0.01, 1, 20, 300})
    void select_ShouldRemainInsideRadiusWithoutSnappingToBlocks(double radius) {
        // Arrange
        EncounterSpawn spawn = new EncounterSpawn("world", new EncounterCenter(-70.2, 50.1), radius);
        for (int sample = 0; sample < 100; sample++) {
            // Act
            EncounterCenter position = positions.select(spawn);
            // Assert
            double distance = Math.hypot(position.x() - spawn.center().x(),
                    position.z() - spawn.center().z());
            assertTrue(distance <= radius + 1e-10);
        }
    }
}
