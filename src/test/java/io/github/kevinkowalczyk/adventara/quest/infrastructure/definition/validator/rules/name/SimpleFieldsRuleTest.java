package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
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
        quest.setQuestType(QuestType.FARMING);
    }

    @Nested
    class Name {

        @Test
        void rejectsAnEmptyName() {
            // Arrange
            quest.setName("");

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo("");

                        assertThat(error.message())
                                .isEqualTo(
                                        QuestValidationMessages.questNameIsEmpty()
                                );
                    });
        }

        @Test
        void rejectsANullName() {
            // Arrange
            quest.setName(null);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isNull();

                        assertThat(error.message())
                                .isEqualTo(
                                        QuestValidationMessages.questNameIsEmpty()
                                );
                    });
        }
    }

    @Nested
    class Description {

        @Test
        void rejectsAnEmptyDescription() {
            // Arrange
            quest.setDescription("");

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_NAME);

                        assertThat(error.message())
                                .isEqualTo(
                                        QuestValidationMessages.questDescriptionIsEmpty()
                                );
                    });
        }

        @Test
        void rejectsANullDescription() {
            // Arrange
            quest.setDescription(null);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_NAME);

                        assertThat(error.message())
                                .isEqualTo(
                                        QuestValidationMessages.questDescriptionIsEmpty()
                                );
                    });
        }
    }

    @Nested
    class Type {

        @Test
        void rejectsAMissingType() {
            // Arrange
            quest.setQuestType(null);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_NAME);

                        assertThat(error.message())
                                .isEqualTo(
                                        QuestValidationMessages.questHasNoType()
                                );
                    });
        }
    }

    @Nested
    class Validate {

        @Test
        void returnsNoErrorsForAValidQuest() {
            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void reportsDescriptionAndTypeErrorsWhenOnlyTheNameIsValid() {
            // Arrange
            quest.setDescription("");
            quest.setQuestType(null);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .hasSize(2)
                    .extracting(ValidationResult::message)
                    .containsExactlyInAnyOrder(
                            QuestValidationMessages.questDescriptionIsEmpty(),
                            QuestValidationMessages.questHasNoType()
                    );

            assertThat(errors)
                    .allSatisfy(error ->
                            assertThat(error.questId())
                                    .isEqualTo(QUEST_NAME)
                    );
        }

        @Test
        void reportsAllErrorsWhenNameDescriptionAndTypeAreMissing() {
            // Arrange
            quest.setName("");
            quest.setDescription("");
            quest.setQuestType(null);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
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
                            assertThat(error.questId())
                                    .isEqualTo("")
                    );
        }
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
