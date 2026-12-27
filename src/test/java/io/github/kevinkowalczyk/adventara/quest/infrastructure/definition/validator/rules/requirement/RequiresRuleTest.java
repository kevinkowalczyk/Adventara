package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequiresConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class RequiresRuleTest {

    private static final String QUEST_A = "QuestA";
    private static final String QUEST_B = "QuestB";

    private final RequiresRule rule = new RequiresRule();
    private final QuestConfig quest = new QuestConfig();

    @Nested
    class NoRequirements {

        @Test
        void returnsNoErrorsWithoutTheBlock() {
            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void returnsNoErrorsForNullLists() {
            // Arrange
            quest.setRequires(new RequiresConfig());

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }
    }

    @Nested
    class Quests {

        @Test
        void returnsNoErrorsForAnExistingQuest() {
            // Arrange
            require(List.of(QUEST_B), Map.of());

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        void reportsABlankQuest(String blank) {
            // Arrange
            require(List.of(blank), Map.of());

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'requires.quests[1]' must not be blank");
        }

        @Test
        void reportsAnEmptyEntry() {
            // Arrange
            require(Arrays.asList(QUEST_B, null), Map.of());

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'requires.quests[2]' must not be empty");
        }

        @Test
        void reportsAnUnknownQuest() {
            // Arrange
            require(List.of("UnknownQuest"), Map.of());

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'requires.quests[1]' does not exist: UnknownQuest");
        }
    }

    @Nested
    class Skills {

        @Test
        void acceptsALevelOfOne() {
            // Arrange
            require(List.of(), Map.of(SkillType.COMBAT, 1));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @ParameterizedTest
        @CsvSource({"0", "-1"})
        void reportsALevelThatIsNotPositive(int level) {
            // Arrange
            require(List.of(), Map.of(SkillType.COMBAT, level));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'requires.skills.COMBAT' must be positive, was " + level);
        }

        @Test
        void reportsAMissingLevel() {
            // Arrange
            Map<SkillType, Integer> skills = new LinkedHashMap<>();
            skills.put(SkillType.COMBAT, null);
            require(List.of(), skills);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'requires.skills.COMBAT' must not be empty");
        }

        @Test
        void reportsAMissingSkill() {
            // Arrange
            Map<SkillType, Integer> skills = new LinkedHashMap<>();
            skills.put(null, 1);
            require(List.of(), skills);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'requires.skills' must not have a blank key");
        }
    }

    @Test
    void returnsAllErrorsAtOnce() {
        // Arrange
        require(List.of(QUEST_B, "UnknownQuest"), Map.of(SkillType.COMBAT, 0));

        // Act
        List<String> errors = validate();

        // Assert
        assertThat(errors).containsExactly(
                "'requires.quests[2]' does not exist: UnknownQuest",
                "'requires.skills.COMBAT' must be positive, was 0");
    }

    private void require(List<String> quests, Map<SkillType, Integer> skills) {
        RequiresConfig requires = new RequiresConfig();
        requires.setQuests(quests);
        requires.setSkills(skills);
        quest.setRequires(requires);
    }

    private List<String> validate() {
        ConfigProblems problems = new ConfigProblems();
        rule.validate(new QuestValidationContext(
                quest, List.of(quest), Set.of(QUEST_A, QUEST_B), Set.of(), Set.of(), Set.of()), problems);
        return problems.lines();
    }
}
