package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SimpleFieldsRuleTest {

    private static final String QUEST_KEY = "test_quest";
    private static final String QUEST_NAME = "TestQuest";
    private static final String QUEST_DESCRIPTION = "Break 10 logs";

    private final SimpleFieldsRule rule = new SimpleFieldsRule();

    private QuestConfig quest;

    @BeforeEach
    void setUp() {
        quest = new QuestConfig();
        quest.setId(QUEST_KEY);
        quest.setName(QUEST_NAME);
        quest.setDescription(QUEST_DESCRIPTION);
    }

    @Nested
    class Name {

        @Test
        void rejectsAnEmptyName() {
            // Arrange
            quest.setName("");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'name' must not be blank");
        }

        @Test
        void rejectsANullName() {
            // Arrange
            quest.setName(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'name' must not be blank");
        }
    }

    @Nested
    class Description {

        @Test
        void rejectsAnEmptyDescription() {
            // Arrange
            quest.setDescription("");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'description' must not be blank");
        }

        @Test
        void rejectsANullDescription() {
            // Arrange
            quest.setDescription(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'description' must not be blank");
        }
    }

    @Nested
    class Validate {

        @Test
        void returnsNoErrorsForAValidQuest() {
            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void reportsTheDescriptionWhenOnlyTheNameIsValid() {
            // Arrange
            quest.setDescription("");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'description' must not be blank");
        }

        @Test
        void reportsAllErrorsWhenNameAndDescriptionAreMissing() {
            // Arrange
            quest.setName("");
            quest.setDescription("");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactlyInAnyOrder(
                    "'name' must not be blank",
                    "'description' must not be blank");
        }
    }

    private List<String> validate() {
        ConfigProblems problems = new ConfigProblems();
        rule.validate(createContext(), problems);
        return problems.lines();
    }

    private QuestValidationContext createContext() {
        Set<String> questNames = quest.getName() == null
                ? Set.of()
                : Set.of(quest.getName());

        return new QuestValidationContext(
                quest,
                List.of(quest),
                questNames,
                Set.of(), Set.of(), Set.of()
        );
    }
}
