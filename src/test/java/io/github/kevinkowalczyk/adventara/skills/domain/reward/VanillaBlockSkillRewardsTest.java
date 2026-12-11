package io.github.kevinkowalczyk.adventara.skills.domain.reward;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class VanillaBlockSkillRewardsTest {

    private final VanillaBlockSkillRewards rewards = new VanillaBlockSkillRewards();

    @Nested
    class ExplicitRewards {

        @ParameterizedTest
        @CsvSource({
                "oak_log, WOODCUTTING, 5",
                "spruce_log, WOODCUTTING, 7",
                "dark_oak_log, WOODCUTTING, 8",
                "birch_log, WOODCUTTING, 8",
                "acacia_log, WOODCUTTING, 7",
                "jungle_log, WOODCUTTING, 8",
                "crimson_stem, WOODCUTTING, 10",
                "warped_stem, WOODCUTTING, 10",
                "oak_leaves, WOODCUTTING, 1",
                "spruce_leaves, WOODCUTTING, 1",
                "birch_leaves, WOODCUTTING, 1",
                "jungle_leaves, WOODCUTTING, 1",
                "stone, MINING, 1",
                "cobblestone, MINING, 1",
                "deepslate, MINING, 2",
                "sand, MINING, 1",
                "red_sand, MINING, 1",
                "gravel, MINING, 1",
                "clay, MINING, 2",
                "ice, MINING, 1",
                "packed_ice, MINING, 2",
                "obsidian, MINING, 20",
                "crying_obsidian, MINING, 25",
                "coal_ore, MINING, 2",
                "deepslate_coal_ore, MINING, 3",
                "iron_ore, MINING, 10",
                "deepslate_iron_ore, MINING, 12",
                "gold_ore, MINING, 15",
                "deepslate_gold_ore, MINING, 17",
                "nether_gold_ore, MINING, 10",
                "diamond_ore, MINING, 50",
                "deepslate_diamond_ore, MINING, 55",
                "emerald_ore, MINING, 45",
                "deepslate_emerald_ore, MINING, 50",
                "redstone_ore, MINING, 8",
                "deepslate_redstone_ore, MINING, 9",
                "lapis_ore, MINING, 8",
                "deepslate_lapis_ore, MINING, 9",
                "ancient_debris, MINING, 100",
                "white_wool, FARMING, 1",
                "wheat, FARMING, 2",
                "carrots, FARMING, 2",
                "potatoes, FARMING, 2",
                "beetroots, FARMING, 2",
                "pumpkin, FARMING, 3",
                "melon, FARMING, 3",
                "sugar_cane, FARMING, 1",
                "cactus, FARMING, 1",
                "nether_wart, FARMING, 3",
                "red_mushroom, FARMING, 2",
                "brown_mushroom, FARMING, 2"
        })
        void preservesEveryExplicitReward(String path, SkillType skill, int xp) {
            // Arrange
            BlockSource source = new BlockSource(BlockKey.minecraft(path), false, false);

            // Act
            var reward = rewards.resolve(source);

            // Assert
            assertThat(reward).contains(new SkillExperienceReward(skill, xp));
        }

        @ParameterizedTest
        @ValueSource(strings = {"dirt", "grass_block"})
        void leavesPreviouslyUnrewardedSourcesWithoutExperience(String path) {
            // Arrange
            BlockSource source = new BlockSource(BlockKey.minecraft(path), false, false);

            // Act
            var reward = rewards.resolve(source);

            // Assert
            assertThat(reward).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {"unknown_source", "air"})
        void ignoresUnknownSources(String path) {
            // Arrange
            BlockSource source = new BlockSource(BlockKey.minecraft(path), false, false);

            // Act
            var reward = rewards.resolve(source);

            // Assert
            assertThat(reward).isEmpty();
        }

        @Test
        void ignoresUnrecognizedNamespaces() {
            // Arrange
            BlockSource source = new BlockSource(new BlockKey("custom:oak_log"), false, false);

            // Act
            var reward = rewards.resolve(source);

            // Assert
            assertThat(reward).isEmpty();
        }

        @Test
        void rejectsNullSources() {
            // Act & Assert
            assertThatNullPointerException().isThrownBy(() -> rewards.resolve(null));
        }

        @Test
        void returnsTheSameRewardOnRepeatedCalls() {
            // Arrange
            BlockSource source = new BlockSource(BlockKey.minecraft("oak_log"), false, false);

            // Act
            var first = rewards.resolve(source);
            var second = rewards.resolve(source);

            // Assert
            assertThat(second).isEqualTo(first);
        }
    }

    @Nested
    class TagFallbacks {

        @ParameterizedTest
        @CsvSource({
                "oak_log, WOODCUTTING, 5",
                "spruce_log, WOODCUTTING, 7",
                "dark_oak_log, WOODCUTTING, 8",
                "birch_log, WOODCUTTING, 8",
                "acacia_log, WOODCUTTING, 7",
                "jungle_log, WOODCUTTING, 8",
                "crimson_stem, WOODCUTTING, 10",
                "warped_stem, WOODCUTTING, 10",
                "oak_leaves, WOODCUTTING, 1",
                "spruce_leaves, WOODCUTTING, 1",
                "birch_leaves, WOODCUTTING, 1",
                "jungle_leaves, WOODCUTTING, 1",
                "stone, MINING, 1",
                "cobblestone, MINING, 1",
                "deepslate, MINING, 2",
                "sand, MINING, 1",
                "red_sand, MINING, 1",
                "gravel, MINING, 1",
                "clay, MINING, 2",
                "ice, MINING, 1",
                "packed_ice, MINING, 2",
                "obsidian, MINING, 20",
                "crying_obsidian, MINING, 25",
                "coal_ore, MINING, 2",
                "deepslate_coal_ore, MINING, 3",
                "iron_ore, MINING, 10",
                "deepslate_iron_ore, MINING, 12",
                "gold_ore, MINING, 15",
                "deepslate_gold_ore, MINING, 17",
                "nether_gold_ore, MINING, 10",
                "diamond_ore, MINING, 50",
                "deepslate_diamond_ore, MINING, 55",
                "emerald_ore, MINING, 45",
                "deepslate_emerald_ore, MINING, 50",
                "redstone_ore, MINING, 8",
                "deepslate_redstone_ore, MINING, 9",
                "lapis_ore, MINING, 8",
                "deepslate_lapis_ore, MINING, 9",
                "ancient_debris, MINING, 100",
                "white_wool, FARMING, 1",
                "wheat, FARMING, 2",
                "carrots, FARMING, 2",
                "potatoes, FARMING, 2",
                "beetroots, FARMING, 2",
                "pumpkin, FARMING, 3",
                "melon, FARMING, 3",
                "sugar_cane, FARMING, 1",
                "cactus, FARMING, 1",
                "nether_wart, FARMING, 3",
                "red_mushroom, FARMING, 2",
                "brown_mushroom, FARMING, 2"
        })
        void prefersExplicitRewardOverBothTags(String path, SkillType skill, int xp) {
            // Arrange
            BlockSource source = new BlockSource(BlockKey.minecraft(path), true, true);

            // Act
            var reward = rewards.resolve(source);

            // Assert
            assertThat(reward).contains(new SkillExperienceReward(skill, xp));
        }

        @Test
        void prefersLogsOverWoolForUnknownTaggedSources() {
            // Arrange
            BlockSource source = new BlockSource(BlockKey.minecraft("new_log"), true, true);

            // Act
            var reward = rewards.resolve(source);

            // Assert
            assertThat(reward).contains(new SkillExperienceReward(SkillType.WOODCUTTING, 1));
        }

        @Test
        void rewardsWoolFallback() {
            // Arrange
            BlockSource source = new BlockSource(BlockKey.minecraft("blue_wool"), false, true);

            // Act
            var reward = rewards.resolve(source);

            // Assert
            assertThat(reward).contains(new SkillExperienceReward(SkillType.FARMING, 1));
        }

        @ParameterizedTest
        @ValueSource(strings = {"dirt", "grass_block"})
        void doesNotRewardExplicitlyUnrewardedSourcesEvenWithTags(String path) {
            // Arrange
            BlockSource source = new BlockSource(BlockKey.minecraft(path), true, true);

            // Act
            var reward = rewards.resolve(source);

            // Assert
            assertThat(reward).isEmpty();
        }
    }
}
