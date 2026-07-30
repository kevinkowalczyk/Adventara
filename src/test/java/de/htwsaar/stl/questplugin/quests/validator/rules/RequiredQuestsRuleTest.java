package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.RequiredQuestsRule;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// checks if each required quest has a valid name and really exists
class RequiredQuestsRuleTest {
    Quest questA;
    Quest questB;
    List<Quest> allQuests;

    @BeforeEach
    void setUp() {
        questA = new Quest();
        questA.setName("QuestA");

        questB = new Quest();
        questB.setName("QuestB");
        allQuests = List.of(questA, questB);
    }

    @Test
    void validate_nonExistingRequiredQuestShouldReturnListWithValidationError() {
        questA.setRequiredQuests(List.of("QuestC"));
        List<QuestValidationError> errors = new RequiredQuestsRule().validate(questA, allQuests);
        assertEquals(1, errors.size());
        assertEquals("Required quest \"QuestC\" does not exist", errors.get(0).message());
    }

    @Test
    void validate_existingRequiredQuestShouldReturnEmptyListOfValidationErrors() {
        questA.setRequiredQuests(List.of("QuestB"));
        List<QuestValidationError> errors = new RequiredQuestsRule().validate(questA, allQuests);
        assertTrue(errors.isEmpty());
    }

    // An empty required quest triggers 2 errors: it's empty, and no quest with that name exists
    @Test
    void validate_emptyRequiredQuestShouldReturnListOfTwoValidationError() {
        questA.setRequiredQuests(List.of(""));
        List<QuestValidationError> errors = new RequiredQuestsRule().validate(questA, allQuests);
        assertEquals(2, errors.size());
        assertEquals("The quest has a null or empty required quest", errors.get(0).message());
        assertEquals("Required quest \"\" does not exist", errors.get(1).message());
    }

    // a null entry required quest triggers 2 errors: it's null, and no quest exists
    @Test
    void validate_nullRequiredQuestShouldReturnListOfTwoValidationError() {

        // List.of() rejects null ArrayList allows it
        List<String> requiredQuest = new ArrayList<>();
        requiredQuest.add(null);

        questA.setRequiredQuests(requiredQuest);
        List<QuestValidationError> errors = new RequiredQuestsRule().validate(questA, allQuests);
        assertEquals(2, errors.size());
        assertEquals("The quest has a null or empty required quest", errors.get(0).message());
        assertEquals("Required quest \"null\" does not exist", errors.get(1).message());
    }
}