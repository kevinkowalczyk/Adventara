package io.github.kevinkowalczyk.adventara.skills.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.ActiveAbilityEffectStore;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.InMemorySkillStore;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class AbilityQueryServiceTest {
    private final UUID player = UUID.randomUUID();
    private final InMemorySkillStore store = new InMemorySkillStore();
    private final ActiveAbilityEffectStore effects = mock(ActiveAbilityEffectStore.class);

    private static NavigableMap<Integer, AbilityValue> levels(Object... pairs) {
        NavigableMap<Integer, AbilityValue> levels = new TreeMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            levels.put((Integer) pairs[index], new AbilityValue(((Number) pairs[index + 1]).doubleValue()));
        }
        return levels;
    }

    private AbilityQueryService service(double nextRoll) {
        RandomGenerator fixed = new FixedRandom(nextRoll);
        return new AbilityQueryService(List.of(
                new AbilityDefinition(SkillType.MINING, AbilityType.DOUBLE_DROP_CHANCE, levels(1, 0.0, 5, 0.5)),
                new AbilityDefinition(SkillType.MINING, AbilityType.XP_MULTIPLIER, levels(2, 1.4)),
                new AbilityDefinition(SkillType.COMBAT, AbilityType.LIFE_STEAL, levels(1, 0.25)),
                new AbilityDefinition(SkillType.COMBAT, AbilityType.CRITICAL_DAMAGE, levels(1, 2.0))),
                store, effects, fixed);
    }

    @Test
    void rollChance_ShouldSucceedBelowTheConfiguredChanceOfTheCurrentLevel() {
        store.put(player, new Skill(5, 0, SkillType.MINING));

        assertThat(service(0.49).rollChance(player, SkillType.MINING, AbilityType.DOUBLE_DROP_CHANCE)).isTrue();
        assertThat(service(0.5).rollChance(player, SkillType.MINING, AbilityType.DOUBLE_DROP_CHANCE)).isFalse();
    }

    @Test
    void rollChance_ShouldTreatAnUncachedSkillAsLevelOne() {
        assertThat(service(0.0).rollChance(player, SkillType.MINING, AbilityType.DOUBLE_DROP_CHANCE))
                .as("level one configures a zero chance, so even the lowest roll fails")
                .isFalse();
        assertThat(service(0.1).rollChance(player, SkillType.COMBAT, AbilityType.LIFE_STEAL)).isTrue();
    }

    @Test
    void rollChance_ShouldNeverSucceedForNonPercentAbilities() {
        store.put(player, new Skill(5, 0, SkillType.MINING));

        assertThat(service(0.0).rollChance(player, SkillType.MINING, AbilityType.XP_MULTIPLIER)).isFalse();
    }

    @Test
    void rollChance_ShouldFailWithoutConfiguredValue() {
        assertThat(service(0.0).rollChance(player, SkillType.FARMING, AbilityType.AUTO_PLANT_SAPLING)).isFalse();
    }

    @Test
    void valueOf_ShouldReturnTheHighestApplicableValueOrEmpty() {
        store.put(player, new Skill(1, 0, SkillType.MINING));
        var service = service(0.0);

        assertThat(service.valueOf(player, SkillType.MINING, AbilityType.XP_MULTIPLIER)).isEmpty();
        store.put(player, new Skill(3, 0, SkillType.MINING));
        assertThat(service.valueOf(player, SkillType.MINING, AbilityType.XP_MULTIPLIER))
                .contains(new AbilityValue(1.4));
        assertThat(service.valueOf(player, SkillType.COMBAT, AbilityType.CRITICAL_DAMAGE))
                .contains(new AbilityValue(2.0));
    }

    @Test
    void catalog_ShouldExposeConfiguredAbilitiesAndLevels() {
        var service = service(0.0);

        assertThat(service.abilityTypesFor(SkillType.MINING))
                .containsExactly(AbilityType.DOUBLE_DROP_CHANCE, AbilityType.XP_MULTIPLIER);
        assertThat(service.levelsFor(SkillType.MINING, AbilityType.DOUBLE_DROP_CHANCE).keySet())
                .containsExactly(1, 5);
        assertThat(service.levelsFor(SkillType.MINING, AbilityType.LIFE_STEAL)).isEmpty();
    }

    @Test
    void isActive_ShouldDelegateToTheEffectStore() {
        when(effects.isActive(player, AbilityType.TREE_FELLER)).thenReturn(true);

        assertThat(service(0.0).isActive(player, AbilityType.TREE_FELLER)).isTrue();
        assertThat(service(0.0).isActive(player, AbilityType.SUPER_BREAKER)).isFalse();
    }

    private record FixedRandom(double value) implements RandomGenerator {
        @Override
        public long nextLong() {
            throw new UnsupportedOperationException();
        }

        @Override
        public double nextDouble() {
            return value;
        }
    }
}
