package io.github.kevinkowalczyk.adventara.skills.domain.reward;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class VanillaEnemySkillRewardsTest {

    private final VanillaEnemySkillRewards rewards = new VanillaEnemySkillRewards();

    @Nested
    class ExplicitRewards {

        @ParameterizedTest
        @CsvSource({
                "zombie, COMBAT, 2",
                "zombified_piglin, COMBAT, 3",
                "piglin, COMBAT, 4",
                "husk, COMBAT, 3",
                "skeleton, COMBAT, 5",
                "stray, COMBAT, 6",
                "wither_skeleton, COMBAT, 12",
                "spider, COMBAT, 3",
                "cave_spider, COMBAT, 4",
                "creeper, COMBAT, 4",
                "enderman, COMBAT, 8",
                "endermite, COMBAT, 1",
                "silverfish, COMBAT, 1",
                "witch, COMBAT, 6",
                "slime, COMBAT, 2",
                "magma_cube, COMBAT, 3",
                "blaze, COMBAT, 10",
                "ghast, COMBAT, 15",
                "hoglin, COMBAT, 5",
                "drowned, COMBAT, 4",
                "phantom, COMBAT, 5",
                "guardian, COMBAT, 8",
                "elder_guardian, COMBAT, 40",
                "shulker, COMBAT, 10",
                "vex, COMBAT, 3",
                "vindicator, COMBAT, 6",
                "evoker, COMBAT, 12",
                "pillager, COMBAT, 5",
                "ravager, COMBAT, 20",
                "warden, COMBAT, 100",
                "wither, COMBAT, 150",
                "ender_dragon, COMBAT, 500"
        })
        void preservesEveryExplicitReward(String path, SkillType skill, int xp) {
            // Arrange
            EnemyKey source = EnemyKey.minecraft(path);

            // Act
            var reward = rewards.resolve(source);

            // Assert
            assertThat(reward).contains(new SkillExperienceReward(skill, xp));
        }

        @Test
        void returnsTheSameRewardOnRepeatedCalls() {
            // Arrange
            EnemyKey source = EnemyKey.minecraft("zombie");

            // Act
            var first = rewards.resolve(source);
            var second = rewards.resolve(source);

            // Assert
            assertThat(second).isEqualTo(first);
        }

        @Test
        void rejectsNullSources() {
            // Act & Assert
            assertThatNullPointerException().isThrownBy(() -> rewards.resolve(null));
        }
    }

    @Nested
    class UnrewardedSources {

        @ParameterizedTest
        @ValueSource(strings = {"cow", "pig", "sheep", "chicken", "rabbit", "horse", "wolf", "cat", "villager", "bee", "fox", "panda", "turtle", "dolphin", "squid", "polar_bear", "llama", "parrot", "ocelot", "mooshroom"})
        void leavesPreviouslyUnrewardedSourcesWithoutExperience(String path) {
            // Arrange
            EnemyKey source = EnemyKey.minecraft(path);

            // Act
            var reward = rewards.resolve(source);

            // Assert
            assertThat(reward).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {"unknown_source", "air"})
        void ignoresUnknownSources(String path) {
            // Arrange
            EnemyKey source = EnemyKey.minecraft(path);

            // Act
            var reward = rewards.resolve(source);

            // Assert
            assertThat(reward).isEmpty();
        }

        @Test
        void ignoresUnrecognizedNamespaces() {
            // Arrange
            EnemyKey source = new EnemyKey("custom:zombie");

            // Act
            var reward = rewards.resolve(source);

            // Assert
            assertThat(reward).isEmpty();
        }
    }
}
