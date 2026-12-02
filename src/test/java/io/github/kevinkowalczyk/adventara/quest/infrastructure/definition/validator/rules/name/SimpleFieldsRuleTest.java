package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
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
        quest.setQuestType(QuestType.FARMING);
    }

    @Test
    void validate_questWithoutNameShouldReturnValidationError() {
        quest.setName("");

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo("");

                    assertThat(error.message())
                            .isEqualTo(
                                    QuestValidationMessages.questNameIsEmpty()
                            );
                });
    }

    @Test
    void validate_questWithNullNameShouldReturnValidationError() {
        quest.setName(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isNull();

                    assertThat(error.message())
                            .isEqualTo(
                                    QuestValidationMessages.questNameIsEmpty()
                            );
                });
    }

    @Test
    void validate_questWithoutDescriptionShouldReturnValidationError() {
        quest.setDescription("");

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(
                                    QuestValidationMessages.questDescriptionIsEmpty()
                            );
                });
    }

    @Test
    void validate_questWithNullDescriptionShouldReturnValidationError() {
        quest.setDescription(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(
                                    QuestValidationMessages.questDescriptionIsEmpty()
                            );
                });
    }

    @Test
    void validate_questWithoutTypeShouldReturnValidationError() {
        quest.setQuestType(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(
                                    QuestValidationMessages.questHasNoType()
                            );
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
                        QuestValidationMessages.questDescriptionIsEmpty(),
                        QuestValidationMessages.questHasNoType()
                );

        assertThat(errors)
                .allSatisfy(error ->
                        assertThat(error.questKey())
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
                        QuestValidationMessages.questNameIsEmpty(),
                        QuestValidationMessages.questDescriptionIsEmpty(),
                        QuestValidationMessages.questHasNoType()
                );

        assertThat(errors)
                .allSatisfy(error ->
                        assertThat(error.questKey())
                                .isEqualTo("")
                );
    }

    private List<ValidationResult> validate() {
        return rule.validate(createContext());
    }

    private QuestValidationContext createContext() {
        Set<String> questNames = quest.getName() == null
                ? Set.of()
                : Set.of(quest.getName());

        return new QuestValidationContext(
                quest,
                List.of(quest),
                questNames,
                Set.of(), Set.of()
        );
    }
}
