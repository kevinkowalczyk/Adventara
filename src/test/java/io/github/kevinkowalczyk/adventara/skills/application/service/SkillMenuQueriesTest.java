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
import org.junit.jupiter.api.Test;

class SkillMenuQueriesTest {
    private static SkillRewardSource xp(String name, int wholeXp) {
        return new SkillRewardSource(name, Experience.fromWholeXp(wholeXp));
    }

    @Test
    void topSources_ShouldSortLimitAndIncludeActualFallbacks() {
        var query = new SkillRewardCatalogQueryService(List.of());
        assertThat(query.topSources(SkillType.COMBAT, 1, 3)).containsExactly(
                xp("Ender Dragon", 500), xp("Wither", 150), xp("Warden", 100));
        assertThat(query.topSources(SkillType.WOODCUTTING, 1, 3)).containsExactly(
                xp("Crimson Stem", 10), xp("Warped Stem", 10), xp("Birch Log", 8));
        assertThat(query.topSources(SkillType.WOODCUTTING, 1, 100)).contains(xp("Any log", 1));
        assertThat(query.topSources(SkillType.FARMING, 1, 100)).contains(xp("Any wool", 1));
        assertThat(query.topSources(SkillType.MINING, 1, 100)).doesNotContain(xp("Dirt", 1));
        assertThat(query.topSources(SkillType.COMBAT, 1, 0)).isEmpty();
        assertThatThrownBy(() -> query.topSources(SkillType.COMBAT, 1, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void topSources_ShouldShowTheExperienceScaledByTheMultiplierOfTheCurrentLevel() {
        var multiplier = new AbilityDefinition(SkillType.WOODCUTTING, AbilityType.XP_MULTIPLIER,
                new TreeMap<>(Map.of(10, new AbilityValue(1.5))));
        var query = new SkillRewardCatalogQueryService(List.of(multiplier));

        assertThat(query.topSources(SkillType.WOODCUTTING, 9, 1)).containsExactly(xp("Crimson Stem", 10));
        assertThat(query.topSources(SkillType.WOODCUTTING, 10, 1)).containsExactly(xp("Crimson Stem", 15));
        assertThat(query.topSources(SkillType.MINING, 10, 1)).singleElement()
                .satisfies(source -> assertThat(source.experienceUnits() % Experience.fromWholeXp(1)).isZero());
    }

    @Test
    void milestones_ShouldMergeSkillsSkipUnchangedValuesAndRemainImmutable() {
        var catalog = new InMemoryAbilityCatalog();
        catalog.put(SkillType.MINING, AbilityType.DOUBLE_DROP_CHANCE, Map.of(
                1, new AbilityValue(0), 10, new AbilityValue(.1), 15, new AbilityValue(.1)));
        catalog.put(SkillType.MINING, AbilityType.SUPER_BREAKER, Map.of(
                10, new AbilityValue(120), 20, new AbilityValue(90)));
        var query = new SkillMilestoneQueryService(catalog);
        var milestones = query.milestonesOf(SkillType.MINING);
        assertThat(milestones.keySet()).containsExactly(1, 10, 20);
        assertThat(milestones.get(10)).extracting(upgrade -> upgrade.abilityType())
                .containsExactly(AbilityType.DOUBLE_DROP_CHANCE, AbilityType.SUPER_BREAKER);
        assertThat(milestones.get(10).getFirst().before()).isEqualTo(new AbilityValue(0));
        assertThat(milestones.get(10).getLast().before()).isNull();
        assertThat(query.milestonesOf(SkillType.FARMING)).isEmpty();
        assertThatThrownBy(() -> milestones.clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> milestones.get(10).clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void remaining_ShouldBePlayerAndAbilitySpecificWithoutResettingCooldown() {
        UUID player = UUID.randomUUID();
        var store = new FakeAbilityCooldownStore();
        var query = new AbilityCooldownQueryService(store);
        store.trigger(player, AbilityType.SUPER_BREAKER, Duration.ofSeconds(17));
        store.trigger(player, AbilityType.TREE_FELLER, Duration.ofSeconds(-1));
        assertThat(query.remaining(player, AbilityType.SUPER_BREAKER)).isEqualTo(Duration.ofSeconds(17));
        assertThat(query.remaining(player, AbilityType.SUPER_BREAKER)).isEqualTo(Duration.ofSeconds(17));
        assertThat(query.remaining(player, AbilityType.TREE_FELLER)).isZero();
        assertThat(query.remaining(UUID.randomUUID(), AbilityType.SUPER_BREAKER)).isZero();
    }
}
