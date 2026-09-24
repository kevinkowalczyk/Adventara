package de.htwsaar.stl.questplugin.quests.validator.rules.name;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.name.QuestValidationMessages;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.name.UniqueNameRule;
import de.htwsaar.stl.questplugin.quest.definition.config.QuestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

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

    @Test
    void validate_uniqueQuestNameShouldReturnNoErrors() {
        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_duplicateQuestNameShouldReturnValidationError() {
        QuestConfig duplicateQuest = createQuest(QUEST_NAME);

        allQuests = List.of(
                quest,
                duplicateQuest
        );

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(
                                    QuestValidationMessages
                                            .questHasNoUniqueName()
                            );
                });
    }

    @Test
    void validate_threeQuestsWithSameNameShouldReturnValidationError() {
        QuestConfig duplicateQuest = createQuest(QUEST_NAME);
        QuestConfig anotherDuplicateQuest = createQuest(QUEST_NAME);

        allQuests = List.of(
                quest,
                duplicateQuest,
                anotherDuplicateQuest
        );

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(
                                    QuestValidationMessages
                                            .questHasNoUniqueName()
                            );
                });
    }

    @Test
    void validate_nullQuestNameShouldReturnNoErrors() {
        quest.setName(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_emptyQuestNameShouldReturnNoErrors() {
        quest.setName("");

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_whitespaceQuestNameShouldBeConsideredAValidName() {
        quest.setName(" ");

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_sameNameWithDifferentCaseShouldReturnNoErrors() {
        QuestConfig otherQuest = createQuest("testquest");

        allQuests = List.of(
                quest,
                otherQuest
        );

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_differentQuestNameShouldNotCauseValidationError() {
        QuestConfig otherQuest = createQuest(OTHER_QUEST_NAME);

        allQuests = List.of(
                quest,
                otherQuest
        );

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_duplicateNameShouldOnlyReturnErrorForValidatedQuest() {
        QuestConfig duplicateQuest = createQuest(QUEST_NAME);
        QuestConfig otherQuest = createQuest(OTHER_QUEST_NAME);

        allQuests = List.of(
                quest,
                duplicateQuest,
                otherQuest
        );

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .hasSize(1)
                .allSatisfy(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(
                                    QuestValidationMessages
                                            .questHasNoUniqueName()
                            );
                });
    }

    @Test
    void validate_nameUniqueAmongMultipleQuestsShouldReturnNoErrors() {
        QuestConfig questB = createQuest("QuestB");
        QuestConfig questC = createQuest("QuestC");

        allQuests = List.of(
                quest,
                questB,
                questC
        );

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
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
                Set.of()
        );
    }

    private QuestConfig createQuest(final String name) {
        QuestConfig quest = new QuestConfig();
        quest.setName(name);
        return quest;
    }
}
