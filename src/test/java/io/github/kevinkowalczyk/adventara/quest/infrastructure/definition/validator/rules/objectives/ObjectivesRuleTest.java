package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objectives;

import java.util.LinkedHashMap;
import java.util.Map;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import static org.assertj.core.api.Assertions.assertThat;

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

        testObjective = new ObjectiveConfig();
        testObjective.setTitle("Objective_1: Kill 10 spiders");
        testObjective.setType(ObjectiveType.ENTITY_KILL);
        testObjective.setTarget("minecraft:spider");
        testObjective.setAmount(10);

        quest.setObjectives(objectives("key", testObjective));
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
            secondObjective.setTitle("Objective_2: Kill 5 wolves");
            secondObjective.setType(ObjectiveType.ENTITY_KILL);
            secondObjective.setTarget("minecraft:wolf");
            secondObjective.setAmount(5);

            Map<String, ObjectiveConfig> both = objectives("key", testObjective);
            both.put("key2", secondObjective);
            quest.setObjectives(both);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void returnsErrorsForEachInvalidObjective() {
            // Arrange
            ObjectiveConfig secondObjective = new ObjectiveConfig();
            secondObjective.setTitle("");
            secondObjective.setType(ObjectiveType.ENTITY_KILL);
            secondObjective.setTarget(null);
            secondObjective.setAmount(0);

            Map<String, ObjectiveConfig> both = objectives("key", testObjective);
            both.put("key2", secondObjective);
            quest.setObjectives(both);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives.key2.title' must not be blank",
                    "'objectives.key2.amount' must be positive, was 0",
                    "'objectives.key2.target' must not be blank");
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
                    "'objectives.key.npc' must not be blank");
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
                    "'objectives.key.npc' must not be blank");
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
                    "'objectives.key.item' must not be blank");
        }
    }

    @Nested
    class CompleteEncounter {

        @Test
        void withEncounterAndDefaultAmountIsValid() {
            // Arrange
            testObjective.setType(ObjectiveType.COMPLETE_ENCOUNTER);
            testObjective.setTarget(null);
            testObjective.setEncounter("morwens_end");
            testObjective.setAmount(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void withoutEncounterOrWithBlankEncounterReportsEncounter() {
            // Arrange
            testObjective.setType(ObjectiveType.COMPLETE_ENCOUNTER);
            testObjective.setTarget(null);
            testObjective.setEncounter("   ");
            testObjective.setAmount(1);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives.key.encounter' must not be blank");
        }

        @Test
        void rejectsAmountGreaterThanOne() {
            // Arrange
            testObjective.setType(ObjectiveType.COMPLETE_ENCOUNTER);
            testObjective.setTarget(null);
            testObjective.setEncounter("morwens_end");
            testObjective.setAmount(2);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives.key.amount' must be 1 for COMPLETE_ENCOUNTER");
        }

        @Test
        void rejectsTargetTagNpcAndItem() {
            // Arrange
            testObjective.setType(ObjectiveType.COMPLETE_ENCOUNTER);
            testObjective.setTarget("minecraft:zombie");
            testObjective.setTag("minecraft:logs");
            testObjective.setNpc("watchman");
            testObjective.setItem("oak_log");
            testObjective.setEncounter("morwens_end");
            testObjective.setAmount(1);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactlyInAnyOrder(
                    "'objectives.key.target' must not be set for COMPLETE_ENCOUNTER",
                    "'objectives.key.tag' must not be set for COMPLETE_ENCOUNTER",
                    "'objectives.key.npc' must not be set for COMPLETE_ENCOUNTER",
                    "'objectives.key.item' must not be set for COMPLETE_ENCOUNTER");
        }

        @Test
        void rejectsEncounterOnOtherObjectiveTypes() {
            // Arrange
            testObjective.setType(ObjectiveType.ENTITY_KILL);
            testObjective.setTarget("minecraft:zombie");
            testObjective.setEncounter("morwens_end");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives.key.encounter' must not be set for ENTITY_KILL");
        }
    }

    @Nested
    class ObjectiveFields {

        @Test
        void whitespaceOnlyKeyReportsTheSameErrorAsEmptyKey() {
            // Arrange
            quest.setObjectives(objectives("", testObjective));
            List<String> emptyKeyErrors = validate();

            quest.setObjectives(objectives("   ", testObjective));

            // Act
            List<String> blankKeyErrors = validate();

            // Assert
            assertThat(emptyKeyErrors).containsExactly("'objectives' must not have a blank key");
            assertThat(blankKeyErrors)
                    .as("a whitespace-only key is no key and must be rejected like an empty one")
                    .isEqualTo(emptyKeyErrors);
        }

        @Test
        void anEntryWithoutContentIsReported() {
            // Arrange
            quest.setObjectives(objectives("key", null));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives.key' must not be empty");
        }

        @Test
        void emptyTitleReportsNoTitle() {
            // Arrange
            testObjective.setTitle("");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives.key.title' must not be blank");
        }

        @Test
        void nullTitleReportsNoTitle() {
            // Arrange
            testObjective.setTitle(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives.key.title' must not be blank");
        }

        @Test
        void missingTargetReportsNoTarget() {
            // Arrange
            testObjective.setTarget(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives.key.target' must not be blank");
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
            assertThat(errors).containsExactly("'objectives.key.amount' must be positive, was 0");
        }

        @Test
        void negativeReportsAmountBelowOne() {
            // Arrange
            testObjective.setAmount(-1);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'objectives.key.amount' must be positive, was -1");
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
            quest.setObjectives(Map.of());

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

    private static Map<String, ObjectiveConfig> objectives(String key, ObjectiveConfig objective) {
        Map<String, ObjectiveConfig> objectives = new LinkedHashMap<>();
        objectives.put(key, objective);
        return objectives;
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
                Set.of(), Set.of(), Set.of()
        );
    }
}
