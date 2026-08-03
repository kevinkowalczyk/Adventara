package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.ObjectivesRule;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObjectivesRuleTest {

    Quest quest;
    Objective testObjective;

    @BeforeEach
    void setUp() {

        quest = new Quest();
        quest.setName("TestQuest");
        quest.setDescription("Baue 10 Holz ab");
        quest.setQuestType(QuestType.FARMING);

        testObjective = new Objective();
        testObjective.setTitle("Objective_1: Kill 10 spiders");
        testObjective.setTarget(QuestTargetType.SPIDER);
        testObjective.setAmount(10);

        quest.setObjectives(List.of(testObjective));
    }

    @Test
    void validate_validObjectiveShouldReturnEmptyListOfValidationErrors() {
        List<QuestValidationError> errors = new ObjectivesRule().validate(quest, List.of(quest));
        assertTrue(errors.isEmpty());
    }

    @Test
    void validate_objectiveWithoutTitlesShouldReturnListWithValidationError() {
        testObjective.setTitle("");
        List<QuestValidationError> errors = new ObjectivesRule().validate(quest, List.of(quest));
        assertEquals(1, errors.size());
        assertEquals("Objective \"\" has no title", errors.get(0).message());
    }

    @Test
    void validate_objectiveWithoutTargetTypeShouldReturnListWithValidationError() {
        testObjective.setTarget(null);
        List<QuestValidationError> errors = new ObjectivesRule().validate(quest, List.of(quest));
        assertEquals(1, errors.size());
        assertEquals("Objective \"" + testObjective.getTitle() + "\" has no target", errors.get(0).message());
    }

    @Test
    void validate_objectiveAmountLessThan1ShouldReturnListWithValidationError() {
        testObjective.setAmount(-1);
        List<QuestValidationError> errors = new ObjectivesRule().validate(quest, List.of(quest));
        assertEquals(1, errors.size());
        assertEquals("Objective \"" + testObjective.getTitle() + "\" has amount < 1", errors.get(0).message());
    }

    @Test
    void validate_questWithoutObjectiveShouldReturnListWithValidationError() {
        quest.setObjectives(List.of());
        List<QuestValidationError> errors = new ObjectivesRule().validate(quest, List.of(quest));
        assertEquals(1, errors.size());
        assertEquals("Quest has no objectives!", errors.get(0).message());
    }

}


















