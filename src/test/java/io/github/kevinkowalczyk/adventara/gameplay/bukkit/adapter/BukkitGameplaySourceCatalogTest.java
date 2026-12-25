package io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.junit.jupiter.api.Test;

class BukkitGameplaySourceCatalogTest extends MockBukkitTestBase {
    private final BukkitGameplaySourceCatalog catalog = new BukkitGameplaySourceCatalog();

    @Test
    void supportsRegisteredNonAirBlocksAndBlockTags() {
        // Act
        boolean stone = catalog.supportsBlock(BlockKey.minecraft("stone"));
        boolean air = catalog.supportsBlock(BlockKey.minecraft("air"));
        boolean moonRock = catalog.supportsBlock(new BlockKey("minecraft:moon_rock"));
        boolean logs = catalog.supportsBlockTag(BlockTagKey.minecraft("logs"));
        boolean moonRocks = catalog.supportsBlockTag(BlockTagKey.minecraft("moon_rocks"));
        var blockKeys = catalog.blockKeys();
        var blockTags = catalog.blockTags();

        // Assert
        assertThat(stone).isTrue();
        assertThat(air).isFalse();
        assertThat(moonRock).isFalse();
        assertThat(logs).isTrue();
        assertThat(moonRocks).isFalse();
        assertThat(blockKeys).contains(BlockKey.minecraft("stone"))
                .doesNotContain(BlockKey.minecraft("air"));
        assertThat(blockTags).contains(BlockTagKey.minecraft("logs"));
    }

    @Test
    void supportsOnlyLivingNonPlayerEntityTypes() {
        // Act
        boolean zombie = catalog.supportsEnemy(EnemyKey.minecraft("zombie"));
        boolean player = catalog.supportsEnemy(EnemyKey.minecraft("player"));
        boolean moonBeast = catalog.supportsEnemy(new EnemyKey("minecraft:moon_beast"));
        var enemyKeys = catalog.enemyKeys();

        // Assert
        assertThat(zombie).isTrue();
        assertThat(player).isFalse();
        assertThat(moonBeast).isFalse();
        assertThat(enemyKeys).contains(EnemyKey.minecraft("zombie"))
                .doesNotContain(EnemyKey.minecraft("player"));
    }
}
