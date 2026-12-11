package io.github.kevinkowalczyk.adventara.skills.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.skills.application.model.SkillRewardSource;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.experience.Experience;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.FakeAbilityCooldownStore;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryAbilityCatalog;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SkillMenuQueriesTest {
    private static SkillRewardSource xp(String name, int wholeXp) {
        return new SkillRewardSource(name, Experience.fromWholeXp(wholeXp));
    }

    @Nested
    class TopSources {

        @Test
        void sortsLimitsAndIncludesActualFallbacks() {
            // Arrange
            var query = new SkillRewardCatalogQueryService(List.of());

            // Act
            var combat = query.topSources(SkillType.COMBAT, 1, 3);
            var woodcutting = query.topSources(SkillType.WOODCUTTING, 1, 3);
            var allWoodcutting = query.topSources(SkillType.WOODCUTTING, 1, 100);
            var allFarming = query.topSources(SkillType.FARMING, 1, 100);
            var allMining = query.topSources(SkillType.MINING, 1, 100);
            var none = query.topSources(SkillType.COMBAT, 1, 0);

            // Assert
            assertThat(combat).containsExactly(
                    xp("Ender Dragon", 500), xp("Wither", 150), xp("Warden", 100));
            assertThat(woodcutting).containsExactly(
                    xp("Crimson Stem", 10), xp("Warped Stem", 10), xp("Birch Log", 8));
            assertThat(allWoodcutting).contains(xp("Any log", 1));
            assertThat(allFarming).contains(xp("Any wool", 1));
            assertThat(allMining).doesNotContain(xp("Dirt", 1));
            assertThat(none).isEmpty();
            assertThatThrownBy(() -> query.topSources(SkillType.COMBAT, 1, -1))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void showsTheExperienceScaledByTheMultiplierOfTheCurrentLevel() {
            // Arrange
            var multiplier = new AbilityDefinition(SkillType.WOODCUTTING, AbilityType.XP_MULTIPLIER,
                    new TreeMap<>(Map.of(10, new AbilityValue(1.5))));
            var query = new SkillRewardCatalogQueryService(List.of(multiplier));

            // Act
            var belowThreshold = query.topSources(SkillType.WOODCUTTING, 9, 1);
            var atThreshold = query.topSources(SkillType.WOODCUTTING, 10, 1);
            var mining = query.topSources(SkillType.MINING, 10, 1);

            // Assert
            assertThat(belowThreshold).containsExactly(xp("Crimson Stem", 10));
            assertThat(atThreshold).containsExactly(xp("Crimson Stem", 15));
            assertThat(mining).singleElement()
                    .satisfies(source -> assertThat(source.experienceUnits() % Experience.fromWholeXp(1)).isZero());
        }
    }

    @Nested
    class Milestones {

        @Test
        void mergesSkillsSkipsUnchangedValuesAndRemainsImmutable() {
            // Arrange
            var catalog = new InMemoryAbilityCatalog();
            catalog.put(SkillType.MINING, AbilityType.DOUBLE_DROP_CHANCE, Map.of(
                    1, new AbilityValue(0), 10, new AbilityValue(.1), 15, new AbilityValue(.1)));
            catalog.put(SkillType.MINING, AbilityType.SUPER_BREAKER, Map.of(
                    10, new AbilityValue(120), 20, new AbilityValue(90)));
            var query = new SkillMilestoneQueryService(catalog);

            // Act
            var milestones = query.milestonesOf(SkillType.MINING);
            var farming = query.milestonesOf(SkillType.FARMING);

            // Assert
            assertThat(milestones.keySet()).containsExactly(1, 10, 20);
            assertThat(milestones.get(10)).extracting(upgrade -> upgrade.abilityType())
                    .containsExactly(AbilityType.DOUBLE_DROP_CHANCE, AbilityType.SUPER_BREAKER);
            assertThat(milestones.get(10).getFirst().before()).isEqualTo(new AbilityValue(0));
            assertThat(milestones.get(10).getLast().before()).isNull();
            assertThat(farming).isEmpty();
            assertThatThrownBy(() -> milestones.clear()).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> milestones.get(10).clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class Remaining {

        @Test
        void isPlayerAndAbilitySpecificWithoutResettingCooldown() {
            // Arrange
            UUID player = UUID.randomUUID();
            var store = new FakeAbilityCooldownStore();
            var query = new AbilityCooldownQueryService(store);
            store.trigger(player, AbilityType.SUPER_BREAKER, Duration.ofSeconds(17));
            store.trigger(player, AbilityType.TREE_FELLER, Duration.ofSeconds(-1));

            // Act
            var firstRead = query.remaining(player, AbilityType.SUPER_BREAKER);
            var secondRead = query.remaining(player, AbilityType.SUPER_BREAKER);
            var expired = query.remaining(player, AbilityType.TREE_FELLER);
            var stranger = query.remaining(UUID.randomUUID(), AbilityType.SUPER_BREAKER);

            // Assert
            assertThat(firstRead).isEqualTo(Duration.ofSeconds(17));
            assertThat(secondRead).isEqualTo(Duration.ofSeconds(17));
            assertThat(expired).isZero();
            assertThat(stranger).isZero();
        }
    }
}
