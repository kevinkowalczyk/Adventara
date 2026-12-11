package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class UniqueNameRuleTest {

    private static final String QUEST_NAME = "TestQuest";
    private static final String OTHER_QUEST_NAME = "OtherQuest";

    private final UniqueNameRule rule = new UniqueNameRule();

    private QuestConfig quest;
    private List<QuestConfig> allQuests;

    @BeforeEach
    void setUp() {
        quest = createQuest(QUEST_NAME);
        allQuests = List.of(quest);
    }

    @Nested
    class Uniqueness {

        @Test
        void returnsNoErrorsForAUniqueName() {
            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void reportsADuplicateName() {
            // Arrange
            QuestConfig duplicateQuest = createQuest(QUEST_NAME);

            allQuests = List.of(
                    quest,
                    duplicateQuest
            );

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
                                        QuestValidationMessages
                                                .questHasNoUniqueName()
                                );
                    });
        }

        @Test
        void reportsThreeQuestsWithTheSameName() {
            // Arrange
            QuestConfig duplicateQuest = createQuest(QUEST_NAME);
            QuestConfig anotherDuplicateQuest = createQuest(QUEST_NAME);

            allQuests = List.of(
                    quest,
                    duplicateQuest,
                    anotherDuplicateQuest
            );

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
                                        QuestValidationMessages
                                                .questHasNoUniqueName()
                                );
                    });
        }

        @Test
        void comparesNamesCaseSensitively() {
            // Arrange
            QuestConfig otherQuest = createQuest("testquest");

            allQuests = List.of(
                    quest,
                    otherQuest
            );

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void ignoresADifferentName() {
            // Arrange
            QuestConfig otherQuest = createQuest(OTHER_QUEST_NAME);

            allQuests = List.of(
                    quest,
                    otherQuest
            );

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void reportsOnlyTheValidatedQuestForADuplicateName() {
            // Arrange
            QuestConfig duplicateQuest = createQuest(QUEST_NAME);
            QuestConfig otherQuest = createQuest(OTHER_QUEST_NAME);

            allQuests = List.of(
                    quest,
                    duplicateQuest,
                    otherQuest
            );

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .hasSize(1)
                    .allSatisfy(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_NAME);

                        assertThat(error.message())
                                .isEqualTo(
                                        QuestValidationMessages
                                                .questHasNoUniqueName()
                                );
                    });
        }

        @Test
        void acceptsANameUniqueAmongMultipleQuests() {
            // Arrange
            QuestConfig questB = createQuest("QuestB");
            QuestConfig questC = createQuest("QuestC");

            allQuests = List.of(
                    quest,
                    questB,
                    questC
            );

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }
    }

    @Nested
    class NullAndBlankNames {

        @Test
        void ignoresANullName() {
            // Arrange
            quest.setName(null);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void ignoresAnEmptyName() {
            // Arrange
            quest.setName("");

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void considersAWhitespaceNameAValidName() {
            // Arrange
            quest.setName(" ");

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }
    }

    private List<ValidationResult> validate() {
        return rule.validate(createContext());
    }

    private QuestValidationContext createContext() {
        Set<String> questNames = allQuests.stream()
                .map(QuestConfig::getName)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return new QuestValidationContext(
                quest,
                allQuests,
                questNames,
                Set.of(), Set.of()
        );
    }

    private QuestConfig createQuest(final String name) {
        QuestConfig quest = new QuestConfig();
        quest.setName(name);
        return quest;
    }
}
