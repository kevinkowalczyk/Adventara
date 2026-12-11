package io.github.kevinkowalczyk.adventara.gameplay.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;
import java.util.HashSet;
import java.util.Set;

class GameplaySourceTest {

    @Nested
    class BlockSourceConstruction {

        @ParameterizedTest
        @CsvSource({"false, false", "true, false", "false, true", "true, true"})
        void retainsBothSkillTagFlags(boolean log, boolean wool) {
            // Arrange
            var key = BlockKey.minecraft("oak_log");

            // Act
            var source = new BlockSource(key, log, wool);

            // Assert
            assertThat(source.key()).isEqualTo(key);
            assertThat(source.log()).isEqualTo(log);
            assertThat(source.wool()).isEqualTo(wool);
            assertThat(source.tags()).hasSize((log ? 1 : 0) + (wool ? 1 : 0));
        }

        @Test
        void copiesAllTagsBeforeTheOriginalCollectionCanChange() {
            // Arrange
            var logs = BlockTagKey.minecraft("logs");
            var custom = new BlockTagKey("adventara:building_materials");
            var tags = new HashSet<>(Set.of(logs, custom));

            // Act
            var source = new BlockSource(BlockKey.minecraft("oak_log"), tags);
            tags.clear();

            // Assert
            assertThat(source.tags()).containsExactlyInAnyOrder(logs, custom);
            assertThat(source.log()).isTrue();
            assertThat(source.wool()).isFalse();
            assertThatThrownBy(() -> source.tags().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class Keys {

        @ParameterizedTest
        @ValueSource(strings = {"", "stone", "minecraft:", ":stone", "Minecraft:stone",
                "minecraft:Stone", "minecraft:a b", "minecraft:a:b", " minecraft:stone"})
        void rejectsNonCanonicalIdentities(String invalid) {
            // Act & Assert
            assertThatThrownBy(() -> new BlockKey(invalid)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new EnemyKey(invalid)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new BlockTagKey(invalid)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void retainsNamespacesAndPathsWithoutNormalization() {
            // Arrange
            String custom = "adventara:forest/goblin-guard";

            // Act & Assert
            assertThat(new EnemyKey(custom).namespacedKey()).isEqualTo(custom);
            assertThat(new BlockKey(custom).namespacedKey()).isEqualTo(custom);
            assertThat(BlockKey.minecraft("oak_log")).isEqualTo(new BlockKey("minecraft:oak_log"));
            assertThat(EnemyKey.minecraft("zombie")).isEqualTo(new EnemyKey("minecraft:zombie"));
        }
    }

    @Nested
    class NullArguments {

        @Test
        void keysAndSourcesRejectNullRatherThanConstructingANullPath() {
            // Act & Assert
            assertThatThrownBy(() -> new BlockKey(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new EnemyKey(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new BlockTagKey(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> BlockKey.minecraft(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> EnemyKey.minecraft(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new BlockSource(null, false, false))
                    .isInstanceOf(NullPointerException.class);
        }
    }
}
