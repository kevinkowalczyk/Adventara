package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objectives;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueKeyRule;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ObjectivesUniqueKeyRuleTest {

    private static final String QUEST_NAME = "TestQuest";

    private final ObjectivesUniqueKeyRule rule =
            new ObjectivesUniqueKeyRule();

    private QuestConfig quest;

    @BeforeEach
    void setUp() {
        quest = new QuestConfig();
        quest.setName(QUEST_NAME);
        quest.setObjectives(new ArrayList<>());
    }

    @Nested
    class MissingObjectives {

        @Test
        void returnsNoErrorsForNullObjectives() {
            // Arrange
            quest.setObjectives(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void returnsNoErrorsForEmptyObjectives() {
            // Arrange
            quest.setObjectives(List.of());

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }
    }

    @Nested
    class UniqueTitles {

        @Test
        void returnsNoErrorsForUniqueTitles() {
            // Arrange
            quest.setObjectives(List.of(
                    objective("Kill Spiders"),
                    objective("Collect Wood")
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void returnsAnErrorForEachDuplicateObjective() {
            // Arrange
            quest.setObjectives(List.of(
                    objective("Kill Spiders"),
                    objective("Kill Spiders")
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives[1].key' is used by more than one objective: Kill Spiders",
                    "'objectives[2].key' is used by more than one objective: Kill Spiders");
        }

        @Test
        void comparesTitlesCaseSensitively() {
            // Arrange
            quest.setObjectives(List.of(
                    objective("Kill Spiders"),
                    objective("kill spiders")
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void returnsAllErrorsForMultipleDuplicateTitles() {
            // Arrange
            quest.setObjectives(List.of(
                    objective("Kill Spiders"),
                    objective("Kill Spiders"),
                    objective("Collect Wood"),
                    objective("Collect Wood")
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactlyInAnyOrder(
                    "'objectives[1].key' is used by more than one objective: Kill Spiders",
                    "'objectives[2].key' is used by more than one objective: Kill Spiders",
                    "'objectives[3].key' is used by more than one objective: Collect Wood",
                    "'objectives[4].key' is used by more than one objective: Collect Wood");
        }
    }

    @Nested
    class BlankTitles {

        @Test
        void ignoresEmptyTitles() {
            // Arrange
            quest.setObjectives(List.of(
                    objective(""),
                    objective("")
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void ignoresNullTitles() {
            // Arrange
            quest.setObjectives(List.of(
                    objective(null),
                    objective(null)
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }
    }

    private ObjectiveConfig objective(String title) {
        ObjectiveConfig objective = new ObjectiveConfig();
        objective.setKey(title);
        objective.setTitle(title);
        objective.setType(ObjectiveType.ENTITY_KILL);
        objective.setTarget("minecraft:spider");
        objective.setAmount(1);
        return objective;
    }

    private List<String> validate() {
        ConfigProblems problems = new ConfigProblems();
        rule.validate(createContext(), problems);
        return problems.lines();
    }

    private QuestValidationContext createContext() {
        return new QuestValidationContext(
                quest,
                List.of(quest),
                Set.of(QUEST_NAME),
                Set.of(), Set.of()
        );
    }
}
