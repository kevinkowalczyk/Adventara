package io.github.kevinkowalczyk.adventara.skills.domain.ability;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinitionIndex;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityUpgrade;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AbilityUpgradePolicyTest {
    private final AbilityUpgradePolicy policy = new AbilityUpgradePolicy(new AbilityDefinitionIndex(List.of(
            new AbilityDefinition(SkillType.MINING, AbilityType.XP_MULTIPLIER,
                    levels(1, 1.0, 5, 1.2)),
            new AbilityDefinition(SkillType.MINING, AbilityType.DOUBLE_DROP_CHANCE,
                    levels(1, 0.05, 3, 0.1)),
            new AbilityDefinition(SkillType.MINING, AbilityType.MAX_HEALTH, levels(4, 1.5)),
            new AbilityDefinition(SkillType.WOODCUTTING, AbilityType.TREE_FELLER,
                    levels(1, 60.0, 10, 30.0)))));

    @Nested
    class Upgrades {

        @Test
        void listsImprovedAbilitiesInAbilityTypeOrder() {
            // Act
            List<AbilityUpgrade> upgrades = policy.upgrades(SkillType.MINING, 1, 5);

            // Assert
            assertThat(upgrades).extracting(AbilityUpgrade::abilityType)
                    .containsExactly(AbilityType.DOUBLE_DROP_CHANCE, AbilityType.XP_MULTIPLIER);
        }

        @Test
        void skipsAbilitiesWithoutValueAtTheOldLevel() {
            // Act
            List<AbilityUpgrade> upgrades = policy.upgrades(SkillType.MINING, 1, 5);

            // Assert
            assertThat(upgrades).extracting(AbilityUpgrade::abilityType)
                    .doesNotContain(AbilityType.MAX_HEALTH);
        }

        @Test
        void treatsLowerValuesAsImprovementForLowerIsBetterAbilities() {
            // Act
            List<AbilityUpgrade> upgrades = policy.upgrades(SkillType.WOODCUTTING, 1, 10);

            // Assert
            assertThat(upgrades).singleElement().satisfies(upgrade -> {
                assertThat(upgrade.abilityType()).isEqualTo(AbilityType.TREE_FELLER);
                assertThat(upgrade.before().value()).isEqualTo(60.0);
                assertThat(upgrade.after().value()).isEqualTo(30.0);
            });
        }

        @Test
        void isEmptyWhenTheAppliedValueDoesNotChange() {
            // Act
            var upgrades = policy.upgrades(SkillType.MINING, 6, 9);

            // Assert
            assertThat(upgrades).isEmpty();
        }
    }

    private static NavigableMap<Integer, AbilityValue> levels(Number... pairs) {
        NavigableMap<Integer, AbilityValue> levels = new TreeMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            levels.put(pairs[index].intValue(), new AbilityValue(pairs[index + 1].doubleValue()));
        }
        return levels;
    }
}
