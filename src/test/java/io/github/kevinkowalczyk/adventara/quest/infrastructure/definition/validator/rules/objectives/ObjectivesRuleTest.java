package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objectives;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveValidationMessages;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesRule;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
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

    @Test
    void validate_validObjectiveShouldReturnNoErrors() {
        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_deliveryWithoutTargetShouldBeValid() {
        testObjective.setType(ObjectiveType.DELIVERY);
        testObjective.setTarget(null);
        testObjective.setNpc("watchman");
        testObjective.setItem("oak_log");

        assertThat(validate()).isEmpty();
    }

    @Test
    void validate_deliveryWithoutNpcShouldReportNpc() {
        testObjective.setType(ObjectiveType.DELIVERY);
        testObjective.setTarget(null);
        testObjective.setItem("oak_log");

        assertThat(validate())
                .extracting(ValidationResult::message)
                .containsExactly(ObjectiveValidationMessages.deliveryHasNoNpc(testObjective.getKey()));
    }

    @Test
    void validate_deliveryWithBlankNpcShouldReportNpc() {
        testObjective.setType(ObjectiveType.DELIVERY);
        testObjective.setTarget(null);
        testObjective.setNpc("   ");
        testObjective.setItem("oak_log");

        assertThat(validate())
                .extracting(ValidationResult::message)
                .containsExactly(ObjectiveValidationMessages.deliveryHasNoNpc(testObjective.getKey()));
    }

    @Test
    void validate_deliveryWithoutItemShouldReportItem() {
        testObjective.setType(ObjectiveType.DELIVERY);
        testObjective.setTarget(null);
        testObjective.setNpc("watchman");

        assertThat(validate())
                .extracting(ValidationResult::message)
                .containsExactly(ObjectiveValidationMessages.deliveryHasNoItem(testObjective.getKey()));
    }

    @Test
    void validate_objectiveWithWhitespaceOnlyKeyShouldReportTheSameErrorAsEmptyKey() {
        testObjective.setKey("");
        List<ValidationResult> emptyKeyErrors = validate();

        testObjective.setKey("   ");
        List<ValidationResult> blankKeyErrors = validate();

        assertThat(emptyKeyErrors)
                .singleElement()
                .extracting(ValidationResult::message)
                .isEqualTo(ObjectiveValidationMessages.objectiveHasNoKey());
        assertThat(blankKeyErrors)
                .as("a whitespace-only key is no key and must be rejected like an empty one")
                .isEqualTo(emptyKeyErrors);
    }

    @Test
    void validate_objectiveWithoutTitleShouldReturnValidationError() {
        testObjective.setTitle("");

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questId())
                            .isEqualTo(QUEST_NAME);
                    assertThat(error.message())
                            .isEqualTo(ObjectiveValidationMessages.objectiveHasNoTitle());
                });
    }

    @Test
    void validate_objectiveWithNullTitleShouldReturnValidationError() {
        testObjective.setTitle(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questId())
                            .isEqualTo(QUEST_NAME);
                    assertThat(error.message())
                            .isEqualTo("Objective \"\" has no title");
                });
    }

    @Test
    void validate_objectiveWithoutTargetShouldReturnValidationError() {
        testObjective.setTarget(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questId())
                            .isEqualTo(QUEST_NAME);
                    assertThat(error.message())
                            .isEqualTo(
                                    "Objective \"" + testObjective.getKey() + "\" has no target"
                            );
                });
    }

    @Test
    void validate_objectiveAmountZeroShouldReturnValidationError() {
        testObjective.setAmount(0);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questId())
                            .isEqualTo(QUEST_NAME);
                    assertThat(error.message())
                            .isEqualTo(
                                    "Objective \"" + testObjective.getKey()
                                            + "\" has amount < 1"
                            );
                });
    }

    @Test
    void validate_objectiveNegativeAmountShouldReturnValidationError() {
        testObjective.setAmount(-1);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questId())
                            .isEqualTo(QUEST_NAME);
                    assertThat(error.message())
                            .isEqualTo(
                                    "Objective \"" + testObjective.getKey()
                                            + "\" has amount < 1"
                            );
                });
    }

    @Test
    void validate_objectiveAmountOneShouldReturnNoErrors() {
        testObjective.setAmount(1);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_questWithoutObjectivesShouldReturnValidationError() {
        quest.setObjectives(List.of());

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questId())
                            .isEqualTo(QUEST_NAME);
                    assertThat(error.message())
                            .isEqualTo("Quest has no objectives!");
                });
    }

    @Test
    void validate_questWithNullObjectivesShouldReturnValidationError() {
        quest.setObjectives(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questId())
                            .isEqualTo(QUEST_NAME);
                    assertThat(error.message())
                            .isEqualTo("Quest has no objectives!");
                });
    }

    @Test
    void validate_multipleValidObjectivesShouldReturnNoErrors() {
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

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_multipleObjectivesShouldReturnErrorsForEachInvalidObjective() {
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

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .hasSize(3);

        assertThat(errors)
                .allSatisfy(error ->
                        assertThat(error.questId())
                                .isEqualTo(QUEST_NAME)
                );
    }

    @Test
    void validate_validObjectiveWithLargeAmountShouldReturnNoErrors() {
        testObjective.setAmount(Integer.MAX_VALUE);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    private List<ValidationResult> validate() {
        return rule.validate(createContext());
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
