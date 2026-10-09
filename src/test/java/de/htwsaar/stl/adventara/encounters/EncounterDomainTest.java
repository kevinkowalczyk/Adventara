package de.htwsaar.stl.adventara.encounters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import de.htwsaar.stl.adventara.encounters.domain.model.Encounter;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterCenter;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterEnemy;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterSpawn;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterWave;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class EncounterDomainTest {
    @Test
    void constructors_ShouldCopyCallerOwnedCollections() {
        // Arrange
        var enemies = new ArrayList<>(List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 8)));
        var wave = new EncounterWave(0, enemies);
        var waves = new ArrayList<>(List.of(wave));
        var spawn = new EncounterSpawn("world", new EncounterCenter(0, 0), 20);

        // Act
        var encounter = new Encounter("rescue", spawn, waves, 180);
        enemies.clear();
        waves.clear();

        // Assert
        assertThat(encounter.waves()).containsExactly(wave);
        assertThat(wave.enemies()).hasSize(1);
    }

    @ParameterizedTest
    @MethodSource("invalidDefinitions")
    void constructors_ShouldRejectInvalidDomainDefinitions(Runnable createDefinition) {
        // Arrange
        Runnable action = createDefinition;

        // Act
        Throwable thrown = catchThrowable(action::run);

        // Assert
        assertThat(thrown).isInstanceOf(IllegalArgumentException.class);
    }

    private static List<Runnable> invalidDefinitions() {
        var spawn = new EncounterSpawn("world", new EncounterCenter(0, 0), 20);
        var enemy = new EncounterEnemy(EnemyKey.minecraft("zombie"), 8);
        var wave = new EncounterWave(0, List.of(enemy));
        return List.of(
                () -> new EncounterCenter(Double.NaN, 0),
                () -> new EncounterSpawn("world", new EncounterCenter(0, 0), 0),
                () -> new EncounterSpawn(" ", new EncounterCenter(0, 0), 20),
                () -> new EncounterEnemy(EnemyKey.minecraft("INVALID"), 1),
                () -> new EncounterEnemy(EnemyKey.minecraft("zombie"), 0),
                () -> new EncounterWave(-1, List.of(enemy)),
                () -> new EncounterWave(0, List.of()),
                () -> new Encounter(" ", spawn, List.of(wave), 180),
                () -> new Encounter("rescue", spawn, List.of(), 180),
                () -> new Encounter("rescue", spawn, List.of(wave), 0));
    }
}
