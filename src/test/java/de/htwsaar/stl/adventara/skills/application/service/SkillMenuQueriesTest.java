package de.htwsaar.stl.adventara.skills.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.htwsaar.stl.adventara.skills.application.model.SkillRewardSource;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.testsupport.FakeAbilityCooldownStore;
import de.htwsaar.stl.adventara.testsupport.InMemoryAbilityCatalog;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SkillMenuQueriesTest {
    @Test
    void topSources_ShouldSortLimitAndIncludeActualFallbacks() {
        var query = new SkillRewardCatalogQueryService();
        assertThat(query.topSources(SkillType.COMBAT, 3)).containsExactly(
                new SkillRewardSource("Ender Dragon", 500),
                new SkillRewardSource("Wither", 150), new SkillRewardSource("Warden", 100));
        assertThat(query.topSources(SkillType.WOODCUTTING, 3)).containsExactly(
                new SkillRewardSource("Crimson Stem", 10),
                new SkillRewardSource("Warped Stem", 10), new SkillRewardSource("Birch Log", 8));
        assertThat(query.topSources(SkillType.WOODCUTTING, 100))
                .contains(new SkillRewardSource("Any log", 1));
        assertThat(query.topSources(SkillType.FARMING, 100))
                .contains(new SkillRewardSource("Any wool", 1));
        assertThat(query.topSources(SkillType.MINING, 100))
                .doesNotContain(new SkillRewardSource("Dirt", 1));
        assertThat(query.topSources(SkillType.COMBAT, 0)).isEmpty();
        assertThatThrownBy(() -> query.topSources(SkillType.COMBAT, -1))
                .isInstanceOf(IllegalArgumentException.class);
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
