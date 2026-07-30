package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.SimpleFieldsRule;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimpleFieldsRuleTest {

    Quest quest;

    @BeforeEach
    void setUp() {

        quest = new Quest();
        quest.setName("TestQuest");
        quest.setDescription("Baue 10 Holz ab");
        quest.setQuestType(QuestType.FARMING);
    }

    @Test
    void validate_questWithoutNameShouldReturnListWithAnError() {

        quest.setName("");

        List<QuestValidationError> errors = new SimpleFieldsRule().validate(quest, List.of(quest));
        assertEquals(1, errors.size());
        assertEquals("Quest name is empty!", errors.get(0).message());
        assertEquals("", errors.get(0).questName());
    }

    @Test
    void validate_questWithoutDescriptionShouldReturnListWithAnError() {

        quest.setDescription("");

        List<QuestValidationError> errors = new SimpleFieldsRule().validate(quest, List.of(quest));
        assertEquals(1, errors.size());
        assertEquals("Quest description is empty", errors.get(0).message());
        assertEquals("TestQuest", errors.get(0).questName());
    }

    @Test
    void validate_questWithoutTypeShouldReturnListWithAnError() {

        quest.setQuestType(null);

        List<QuestValidationError> errors = new SimpleFieldsRule().validate(quest, List.of(quest));
        assertEquals(1, errors.size());
        assertEquals("Quest has no type!", errors.get(0).message());
        assertEquals("TestQuest", errors.get(0).questName());
    }

    @Test
    void validate_validQuestShouldReturnEmptyList() {

        List<QuestValidationError> errors = new SimpleFieldsRule().validate(quest, List.of(quest));
        assertTrue(errors.isEmpty());
    }
}