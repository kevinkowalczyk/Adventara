package io.github.kevinkowalczyk.adventara.skills.domain.ability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinitionIndex;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.time.Duration;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class ActivatableAbilityTest {
    private final ActivatableAbility treeFeller = ActivatableAbility.ALL.stream()
            .filter(ability -> ability.ability() == AbilityType.TREE_FELLER).findFirst().orElseThrow();
    private final AbilityDefinitionIndex definitions = new AbilityDefinitionIndex(List.of(
            new AbilityDefinition(SkillType.WOODCUTTING, AbilityType.TREE_FELLER,
                    levels(5, 0.0, 10, 90.5))));

    @Test
    void all_ShouldListTreeFellerAndSuperBreakerWithFifteenSecondsActive() {
        assertThat(ActivatableAbility.ALL).extracting(ActivatableAbility::ability)
                .containsExactlyInAnyOrder(AbilityType.TREE_FELLER, AbilityType.SUPER_BREAKER);
        assertThat(ActivatableAbility.ALL).allSatisfy(ability ->
                assertThat(ability.activeDuration()).isEqualTo(Duration.ofSeconds(15)));
        assertThat(treeFeller.skill()).isEqualTo(SkillType.WOODCUTTING);
    }

    @Test
    void isUnlocked_ShouldRequireAPositiveConfiguredValue() {
        assertThat(treeFeller.isUnlocked(definitions, 4)).isFalse();
        assertThat(treeFeller.isUnlocked(definitions, 5)).isFalse();
        assertThat(treeFeller.isUnlocked(definitions, 10)).isTrue();
    }

    @Test
    void cooldownAt_ShouldConvertSecondsToDuration() {
        assertThat(treeFeller.cooldownAt(definitions, 12)).isEqualTo(Duration.ofMillis(90_500));
    }

    @Test
    void cooldownAt_ShouldRejectMissingOrNonPositiveValues() {
        assertThatThrownBy(() -> treeFeller.cooldownAt(definitions, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("TREE_FELLER has no valid Cooldown at level: 5");
        assertThatThrownBy(() -> treeFeller.cooldownAt(definitions, 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static NavigableMap<Integer, AbilityValue> levels(Number... pairs) {
        NavigableMap<Integer, AbilityValue> levels = new TreeMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            levels.put(pairs[index].intValue(), new AbilityValue(pairs[index + 1].doubleValue()));
        }
        return levels;
    }
}
