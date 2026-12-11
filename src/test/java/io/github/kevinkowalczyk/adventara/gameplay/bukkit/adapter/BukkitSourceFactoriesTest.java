package io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class BukkitSourceFactoriesTest extends MockBukkitTestBase {

    @Nested
    class BlockFactory {

        @Test
        void capturesMaterialKeyAndServerLogMembership() {
            // Arrange
            BukkitBlockSourceFactory factory = new BukkitBlockSourceFactory();

            // Act
            var log = factory.capture(Material.OAK_LOG);
            var dirt = factory.capture(Material.DIRT);

            // Assert
            assertThat(log.key()).isEqualTo(BlockKey.minecraft("oak_log"));
            assertThat(log.tags()).contains(BlockTagKey.minecraft("logs"));
            assertThat(dirt.key()).isEqualTo(BlockKey.minecraft("dirt"));
            assertThat(dirt.tags()).doesNotContain(BlockTagKey.minecraft("logs"));
        }
    }

    @Nested
    class EnemyFactory {

        @Test
        void mapsKnownTypesAndRejectsTheUnknownSentinel() {
            // Arrange
            BukkitEnemyKeyFactory factory = new BukkitEnemyKeyFactory();

            // Act
            var zombie = factory.capture(EntityType.ZOMBIE);
            var unknown = factory.capture(EntityType.UNKNOWN);

            // Assert
            assertThat(zombie).contains(EnemyKey.minecraft("zombie"));
            assertThat(unknown).isEmpty();
        }
    }
}
