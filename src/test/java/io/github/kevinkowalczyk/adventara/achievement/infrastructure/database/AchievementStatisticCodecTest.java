package io.github.kevinkowalczyk.adventara.achievement.infrastructure.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.ActionStatisticType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AchievementStatisticCodecTest {

    @Nested
    class Codec {

        @Test
        void keepsHistoricalDatabaseTypesAndWildcardSpelling() {
            // Arrange
            var block = AchievementStatisticCodec.decode("BLOCK_BROKEN", "minecraft:oak_log");
            var entity = AchievementStatisticCodec.decode("ENTITY_KILLED", "minecraft:zombie");
            var total = AchievementStatisticCodec.decode("BLOCK_BROKEN", "*");

            // Assert
            assertThat(block.type()).isEqualTo(ActionStatisticType.BLOCK_BROKEN);
            assertThat(block.target()).isEqualTo(new AchievementTarget.Block(BlockKey.minecraft("oak_log")));
            assertThat(entity.target()).isEqualTo(new AchievementTarget.Entity(EnemyKey.minecraft("zombie")));
            assertThat(total.target()).isSameAs(AchievementTarget.All.INSTANCE);
            assertThat(AchievementStatisticCodec.encodeTarget(block.target())).isEqualTo("minecraft:oak_log");
            assertThat(AchievementStatisticCodec.encodeTarget(entity.target())).isEqualTo("minecraft:zombie");
            assertThat(AchievementStatisticCodec.encodeTarget(total.target())).isEqualTo("*");
        }

        @Test
        void roundTripsBlockTagsSeparatelyFromExactBlockKeys() {
            // Arrange
            var target = new AchievementTarget.BlockTag(BlockTagKey.minecraft("logs"));

            // Act
            String encoded = AchievementStatisticCodec.encodeTarget(target);
            var decoded = AchievementStatisticCodec.decode("BLOCK_BROKEN", encoded);

            // Assert
            assertThat(encoded).isEqualTo("#minecraft:logs");
            assertThat(decoded.target()).isEqualTo(target);
            assertThatThrownBy(() -> AchievementStatisticCodec.decode("ENTITY_KILLED", encoded))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    class Decode {

        @Test
        void rejectsDerivedStatisticsAndWrongActionTargetKinds() {
            // Act & Assert
            assertThatThrownBy(() -> AchievementStatisticCodec.decode("SKILL_LEVEL", "MINING"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("SKILL_LEVEL/MINING");
            assertThatThrownBy(() -> AchievementStatisticCodec.decode("BLOCK_BROKEN", "GOBLIN"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("BLOCK_BROKEN/GOBLIN");
        }
    }
}
