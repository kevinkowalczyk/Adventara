package de.htwsaar.stl.questplugin.quests.validator.rules.name;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.name.QuestValidationMessages;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.name.UniqueNameRule;
import de.htwsaar.stl.questplugin.quest.model.Quest;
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

    private Quest quest;
    private List<Quest> allQuests;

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
        Quest duplicateQuest = createQuest(QUEST_NAME);

        allQuests = List.of(
                quest,
                duplicateQuest
        );

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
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
        Quest duplicateQuest = createQuest(QUEST_NAME);
        Quest anotherDuplicateQuest = createQuest(QUEST_NAME);

        allQuests = List.of(
                quest,
                duplicateQuest,
                anotherDuplicateQuest
        );

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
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
        Quest otherQuest = createQuest("testquest");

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
        Quest otherQuest = createQuest(OTHER_QUEST_NAME);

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
        Quest duplicateQuest = createQuest(QUEST_NAME);
        Quest otherQuest = createQuest(OTHER_QUEST_NAME);

        allQuests = List.of(
                quest,
                duplicateQuest,
                otherQuest
        );

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .hasSize(1)
                .allSatisfy(error -> {
                    assertThat(error.questName())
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
        Quest questB = createQuest("QuestB");
        Quest questC = createQuest("QuestC");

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
                .map(Quest::getName)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return new QuestValidationContext(
                quest,
                allQuests,
                questNames,
                Set.of()
        );
    }

    private Quest createQuest(final String name) {
        Quest quest = new Quest();
        quest.setName(name);
        return quest;
    }
}