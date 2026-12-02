package io.github.kevinkowalczyk.adventara.quest.bukkit.adapter.target;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.junit.jupiter.api.Test;

class BukkitQuestSourceCatalogTest extends MockBukkitTestBase {
    private final BukkitQuestSourceCatalog catalog = new BukkitQuestSourceCatalog();

    @Test
    void catalogUsesRegisteredNonAirBlocksAndBlockTags() {
        assertThat(catalog.supportsBlock(BlockKey.minecraft("stone"))).isTrue();
        assertThat(catalog.supportsBlock(BlockKey.minecraft("air"))).isFalse();
        assertThat(catalog.supportsBlock(new BlockKey("minecraft:moon_rock"))).isFalse();
        assertThat(catalog.supportsBlockTag(BlockTagKey.minecraft("logs"))).isTrue();
        assertThat(catalog.supportsBlockTag(BlockTagKey.minecraft("moon_rocks"))).isFalse();
        assertThat(catalog.blockKeys()).contains(BlockKey.minecraft("stone"))
                .doesNotContain(BlockKey.minecraft("air"));
        assertThat(catalog.blockTags()).contains(BlockTagKey.minecraft("logs"));
    }

    @Test
    void catalogSupportsOnlyLivingNonPlayerEntityTypes() {
        assertThat(catalog.supportsEnemy(EnemyKey.minecraft("zombie"))).isTrue();
        assertThat(catalog.supportsEnemy(EnemyKey.minecraft("player"))).isFalse();
        assertThat(catalog.supportsEnemy(new EnemyKey("minecraft:moon_beast"))).isFalse();
        assertThat(catalog.enemyKeys()).contains(EnemyKey.minecraft("zombie"))
                .doesNotContain(EnemyKey.minecraft("player"));
    }
}
