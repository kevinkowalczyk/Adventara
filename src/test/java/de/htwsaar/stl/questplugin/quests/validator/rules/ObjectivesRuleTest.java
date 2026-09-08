package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.objective.ObjectivesRule;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class ObjectivesRuleTest {

    private static final String QUEST_NAME = "TestQuest";
    private static final String QUEST_DESCRIPTION = "Baue 10 Holz ab";

    private final ObjectivesRule rule = new ObjectivesRule();

    private Quest quest;
    private Objective testObjective;

    @BeforeEach
    void setUp() {
        quest = new Quest();
        quest.setName(QUEST_NAME);
        quest.setDescription(QUEST_DESCRIPTION);
        quest.setQuestType(QuestType.FARMING);

        testObjective = new Objective();
        testObjective.setTitle("Objective_1: Kill 10 spiders");
        testObjective.setTarget(QuestTargetType.SPIDER);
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
    void validate_objectiveWithoutTitleShouldReturnValidationError() {
        testObjective.setTitle("");

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);
                    assertThat(error.message())
                            .isEqualTo("Objective \"\" has no title");
                });
    }

    @Test
    void validate_objectiveWithNullTitleShouldReturnValidationError() {
        testObjective.setTitle(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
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
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);
                    assertThat(error.message())
                            .isEqualTo(
                                    "Objective \"" + testObjective.getTitle() + "\" has no target"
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
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);
                    assertThat(error.message())
                            .isEqualTo(
                                    "Objective \"" + testObjective.getTitle()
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
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);
                    assertThat(error.message())
                            .isEqualTo(
                                    "Objective \"" + testObjective.getTitle()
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
                    assertThat(error.questName())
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
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);
                    assertThat(error.message())
                            .isEqualTo("Quest has no objectives!");
                });
    }

    @Test
    void validate_multipleValidObjectivesShouldReturnNoErrors() {
        Objective secondObjective = new Objective();
        secondObjective.setTitle("Objective_2: Kill 5 wolves");
        secondObjective.setTarget(QuestTargetType.WOLF);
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
        Objective secondObjective = new Objective();
        secondObjective.setTitle("");
        secondObjective.setTarget(null);
        secondObjective.setAmount(0);

        quest.setObjectives(List.of(
                testObjective,
                secondObjective
        ));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .hasSize(3)
                .extracting(ValidationResult::message)
                .containsExactlyInAnyOrder(
                        "Objective \"\" has no title",
                        "Objective \"\" has no target",
                        "Objective \"\" has amount < 1"
                );

        assertThat(errors)
                .allSatisfy(error ->
                        assertThat(error.questName())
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
                Set.of()
        );
    }
}