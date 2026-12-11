package io.github.kevinkowalczyk.adventara.skills.domain.ability.definition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AbilityDefinitionIndexTest {

    @Nested
    class HighestApplicableAbility {

        @ParameterizedTest
        @MethodSource("applicableThresholdCases")
        void selectsTheGreatestReachedThreshold(
                int level, Optional<AbilityValue> expected) {
            // Arrange
            AbilityDefinitionIndex index = new AbilityDefinitionIndex(List.of(
                    definition(SkillType.MINING, AbilityType.MAX_HEALTH,
                            levels(1, 1.0, 5, 1.2, 12, 1.5))));

            // Act
            Optional<AbilityValue> selected =
                    index.highestApplicableAbility(SkillType.MINING, AbilityType.MAX_HEALTH, level);

            // Assert
            assertThat(selected).isEqualTo(expected);
        }

        static Stream<Arguments> applicableThresholdCases() {
            return Stream.of(
                    Arguments.of(0, Optional.empty()),
                    Arguments.of(1, Optional.of(new AbilityValue(1.0))),
                    Arguments.of(9, Optional.of(new AbilityValue(1.2))),
                    Arguments.of(12, Optional.of(new AbilityValue(1.5))),
                    Arguments.of(50, Optional.of(new AbilityValue(1.5))));
        }
    }

    @Nested
    class Constructor {

        @Test
        void rejectsMissingAbilityValuesBeforePublishingTheSnapshot() {
            // Arrange
            NavigableMap<Integer, AbilityValue> invalid = new TreeMap<>();
            invalid.put(1, null);
            AbilityDefinition definition = new AbilityDefinition(
                    SkillType.COMBAT, AbilityType.MAX_HEALTH, invalid);

            // Act & Assert
            assertThatThrownBy(() -> new AbilityDefinitionIndex(List.of(definition)))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("ability value");
        }

        @Test
        void usesLastDuplicateDefinitionWithoutMergingThresholds() {
            // Arrange
            AbilityDefinitionIndex index = new AbilityDefinitionIndex(List.of(
                    definition(SkillType.MINING, AbilityType.MAX_HEALTH,
                            levels(1, 1.0, 10, 2.0)),
                    definition(SkillType.MINING, AbilityType.MAX_HEALTH,
                            levels(4, 1.4))));

            // Act
            NavigableMap<Integer, AbilityValue> selectedLevels =
                    index.levelsFor(SkillType.MINING, AbilityType.MAX_HEALTH);
            Optional<AbilityValue> beforeThreshold =
                    index.highestApplicableAbility(SkillType.MINING, AbilityType.MAX_HEALTH, 3);
            Optional<AbilityValue> atThreshold =
                    index.highestApplicableAbility(SkillType.MINING, AbilityType.MAX_HEALTH, 4);

            // Assert
            assertThat(selectedLevels).containsExactlyEntriesOf(levels(4, 1.4));
            assertThat(beforeThreshold).isEmpty();
            assertThat(atThreshold).contains(new AbilityValue(1.4));
        }

        @Test
        void copiesDefinitionsAndExposesImmutableViews() {
            // Arrange
            NavigableMap<Integer, AbilityValue> sourceLevels = levels(1, 1.0, 5, 1.5);
            List<AbilityDefinition> definitions = new ArrayList<>(List.of(
                    new AbilityDefinition(SkillType.MINING, AbilityType.MAX_HEALTH, sourceLevels)));
            AbilityDefinitionIndex index = new AbilityDefinitionIndex(definitions);

            sourceLevels.put(5, new AbilityValue(3.0));
            sourceLevels.put(9, new AbilityValue(9.0));
            definitions.clear();

            // Act
            NavigableMap<Integer, AbilityValue> snapshot =
                    index.levelsFor(SkillType.MINING, AbilityType.MAX_HEALTH);

            // Assert
            assertThat(snapshot).containsExactlyEntriesOf(levels(1, 1.0, 5, 1.5));
            assertThatThrownBy(() -> snapshot.put(10, new AbilityValue(10.0)))
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> index.abilityTypesFor(SkillType.MINING).clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class Lookup {

        @Test
        void returnsEmptyResultsForMissingSkillOrAbility() {
            // Arrange
            AbilityDefinitionIndex index = new AbilityDefinitionIndex(List.of(
                    definition(SkillType.MINING, AbilityType.MAX_HEALTH, levels(1, 1.0))));

            // Act
            NavigableMap<Integer, AbilityValue> missingSkillLevels =
                    index.levelsFor(SkillType.WOODCUTTING, AbilityType.MAX_HEALTH);
            Set<AbilityType> missingSkillAbilities = index.abilityTypesFor(SkillType.WOODCUTTING);
            Optional<AbilityValue> missingAbility =
                    index.highestApplicableAbility(SkillType.MINING, AbilityType.ATTACK_DAMAGE, 10);

            // Assert
            assertThat(missingSkillLevels).isEmpty();
            assertThat(missingSkillAbilities).isEmpty();
            assertThat(missingAbility).isEmpty();
        }
    }

    private static AbilityDefinition definition(
            SkillType skill, AbilityType ability, NavigableMap<Integer, AbilityValue> levels) {
        return new AbilityDefinition(skill, ability, levels);
    }

    private static NavigableMap<Integer, AbilityValue> levels(double... thresholdValues) {
        NavigableMap<Integer, AbilityValue> levels = new TreeMap<>();
        for (int index = 0; index < thresholdValues.length; index += 2) {
            levels.put((int) thresholdValues[index], new AbilityValue(thresholdValues[index + 1]));
        }
        return levels;
    }
}
