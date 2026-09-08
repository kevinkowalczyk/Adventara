package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.name.SimpleFieldsRule;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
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

class SimpleFieldsRuleTest {

    private static final String QUEST_NAME = "TestQuest";
    private static final String QUEST_DESCRIPTION = "Break 10 logs";
    private static final String EMPTY_NAME_ERROR = "Quest name is empty!";
    private static final String EMPTY_DESCRIPTION_ERROR = "Quest description is empty";
    private static final String MISSING_TYPE_ERROR = "Quest has no type!";

    private final SimpleFieldsRule rule = new SimpleFieldsRule();

    private Quest quest;

    @BeforeEach
    void setUp() {
        quest = new Quest();
        quest.setName(QUEST_NAME);
        quest.setDescription(QUEST_DESCRIPTION);
        quest.setQuestType(QuestType.FARMING);
    }

    @Test
    void validate_questWithoutNameShouldReturnValidationError() {
        quest.setName("");

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
                            .isEqualTo("");

                    assertThat(error.message())
                            .isEqualTo(EMPTY_NAME_ERROR);
                });
    }

    @Test
    void validate_questWithNullNameShouldReturnValidationError() {
        quest.setName(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
                            .isNull();

                    assertThat(error.message())
                            .isEqualTo(EMPTY_NAME_ERROR);
                });
    }

    @Test
    void validate_questWithoutDescriptionShouldReturnValidationError() {
        quest.setDescription("");

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(EMPTY_DESCRIPTION_ERROR);
                });
    }

    @Test
    void validate_questWithNullDescriptionShouldReturnValidationError() {
        quest.setDescription(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(EMPTY_DESCRIPTION_ERROR);
                });
    }

    @Test
    void validate_questWithoutTypeShouldReturnValidationError() {
        quest.setQuestType(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(MISSING_TYPE_ERROR);
                });
    }

    @Test
    void validate_validQuestShouldReturnNoErrors() {
        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_questWithOnlyNameShouldReturnDescriptionAndTypeErrors() {
        quest.setDescription("");
        quest.setQuestType(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .hasSize(2)
                .extracting(ValidationResult::message)
                .containsExactlyInAnyOrder(
                        EMPTY_DESCRIPTION_ERROR,
                        MISSING_TYPE_ERROR
                );

        assertThat(errors)
                .allSatisfy(error ->
                        assertThat(error.questName())
                                .isEqualTo(QUEST_NAME)
                );
    }

    @Test
    void validate_questWithoutNameDescriptionAndTypeShouldReturnAllValidationErrors() {
        quest.setName("");
        quest.setDescription("");
        quest.setQuestType(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .hasSize(3)
                .extracting(ValidationResult::message)
                .containsExactlyInAnyOrder(
                        EMPTY_NAME_ERROR,
                        EMPTY_DESCRIPTION_ERROR,
                        MISSING_TYPE_ERROR
                );

        assertThat(errors)
                .allSatisfy(error ->
                        assertThat(error.questName())
                                .isEqualTo("")
                );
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