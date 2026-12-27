package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objectives;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesRule;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ObjectivesRuleTest {

    private static final String QUEST_NAME = "TestQuest";
    private static final String QUEST_DESCRIPTION = "Baue 10 Holz ab";

    private final ObjectivesRule rule = new ObjectivesRule();

    private QuestConfig quest;
    private ObjectiveConfig testObjective;

    @BeforeEach
    void setUp() {
        quest = new QuestConfig();
        quest.setId(QUEST_NAME);
        quest.setName(QUEST_NAME);
        quest.setDescription(QUEST_DESCRIPTION);
        quest.setQuestType(QuestType.FARMING);

        testObjective = new ObjectiveConfig();
        testObjective.setKey("key");
        testObjective.setTitle("Objective_1: Kill 10 spiders");
        testObjective.setType(ObjectiveType.ENTITY_KILL);
        testObjective.setTarget("minecraft:spider");
        testObjective.setAmount(10);

        quest.setObjectives(List.of(testObjective));
    }

    @Nested
    class Validate {

        @Test
        void returnsNoErrorsForAValidObjective() {
            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void returnsNoErrorsForMultipleValidObjectives() {
            // Arrange
            ObjectiveConfig secondObjective = new ObjectiveConfig();
            secondObjective.setKey("key2");
            secondObjective.setTitle("Objective_2: Kill 5 wolves");
            secondObjective.setType(ObjectiveType.ENTITY_KILL);
            secondObjective.setTarget("minecraft:wolf");
            secondObjective.setAmount(5);

            quest.setObjectives(List.of(
                    testObjective,
                    secondObjective
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void returnsErrorsForEachInvalidObjective() {
            // Arrange
            ObjectiveConfig secondObjective = new ObjectiveConfig();
            secondObjective.setKey("key2");
            secondObjective.setTitle("");
            secondObjective.setType(ObjectiveType.ENTITY_KILL);
            secondObjective.setTarget(null);
            secondObjective.setAmount(0);

            quest.setObjectives(List.of(
                    testObjective,
                    secondObjective
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives[2].title' must not be blank",
                    "'objectives[2].amount' must be positive, was 0",
                    "'objectives[2].target' must not be blank");
        }
    }

    @Nested
    class Delivery {

        @Test
        void withoutTargetIsValid() {
            // Arrange
            testObjective.setType(ObjectiveType.DELIVERY);
            testObjective.setTarget(null);
            testObjective.setNpc("watchman");
            testObjective.setItem("oak_log");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void withoutNpcReportsNpc() {
            // Arrange
            testObjective.setType(ObjectiveType.DELIVERY);
            testObjective.setTarget(null);
            testObjective.setItem("oak_log");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives[1].npc' must not be blank");
        }

        @Test
        void withBlankNpcReportsNpc() {
            // Arrange
            testObjective.setType(ObjectiveType.DELIVERY);
            testObjective.setTarget(null);
            testObjective.setNpc("   ");
            testObjective.setItem("oak_log");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives[1].npc' must not be blank");
        }

        @Test
        void withoutItemReportsItem() {
            // Arrange
            testObjective.setType(ObjectiveType.DELIVERY);
            testObjective.setTarget(null);
            testObjective.setNpc("watchman");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives[1].item' must not be blank");
        }
    }

    @Nested
    class ObjectiveFields {

        @Test
        void whitespaceOnlyKeyReportsTheSameErrorAsEmptyKey() {
            // Arrange
            testObjective.setKey("");
            List<String> emptyKeyErrors = validate();

            testObjective.setKey("   ");

            // Act
            List<String> blankKeyErrors = validate();

            // Assert
            assertThat(emptyKeyErrors).containsExactly("'objectives[1].key' must not be blank");
            assertThat(blankKeyErrors)
                    .as("a whitespace-only key is no key and must be rejected like an empty one")
                    .isEqualTo(emptyKeyErrors);
        }

        @Test
        void emptyTitleReportsNoTitle() {
            // Arrange
            testObjective.setTitle("");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives[1].title' must not be blank");
        }

        @Test
        void nullTitleReportsNoTitle() {
            // Arrange
            testObjective.setTitle(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives[1].title' must not be blank");
        }

        @Test
        void missingTargetReportsNoTarget() {
            // Arrange
            testObjective.setTarget(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives[1].target' must not be blank");
        }
    }

    @Nested
    class Amount {

        @Test
        void zeroReportsAmountBelowOne() {
            // Arrange
            testObjective.setAmount(0);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives[1].amount' must be positive, was 0");
        }

        @Test
        void negativeReportsAmountBelowOne() {
            // Arrange
            testObjective.setAmount(-1);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives[1].amount' must be positive, was -1");
        }

        @Test
        void oneIsValid() {
            // Arrange
            testObjective.setAmount(1);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void largeAmountIsValid() {
            // Arrange
            testObjective.setAmount(Integer.MAX_VALUE);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }
    }

    @Nested
    class QuestObjectives {

        @Test
        void emptyListReportsNoObjectives() {
            // Arrange
            quest.setObjectives(List.of());

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives' must not be empty");
        }

        @Test
        void nullListReportsNoObjectives() {
            // Arrange
            quest.setObjectives(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives' must not be empty");
        }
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
                Set.of(quest.getName()),
                Set.of(), Set.of()
        );
    }
}
