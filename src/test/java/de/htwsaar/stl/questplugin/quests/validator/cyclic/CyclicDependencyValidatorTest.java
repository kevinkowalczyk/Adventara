package de.htwsaar.stl.questplugin.quests.validator.cyclic;

import de.htwsaar.stl.questplugin.quest.definition.validator.cyclic.CyclicDependencyValidator;
import de.htwsaar.stl.questplugin.quest.definition.validator.cyclic.CyclicDependencyValidatorImpl;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;

import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.model.RequirementType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CyclicDependencyValidatorTest {

    List<Quest> quests;
    CyclicDependencyValidator cyclicDependencyValidator = new CyclicDependencyValidatorImpl();

    @BeforeEach
    void setUp() {
        quests = new ArrayList<>();

        Quest quest = new Quest();
        quest.setId("TestQuest1");
        quest.setName("TestQuest1");
        quest.setDescription("Baue 10 Holz ab");
        quest.setQuestType(QuestType.FARMING);

        Objective testObjective = new Objective();
        testObjective.setTitle("Objective_1: Kill 10 spiders");
        testObjective.setTarget(QuestTargetType.SPIDER);
        testObjective.setAmount(10);

        quest.setObjectives(List.of(testObjective));

        quests.add(quest);

        Quest quest2 = new Quest();
        quest2.setId("TestQuest2");
        quest2.setName("TestQuest2");
        quest2.setDescription("Baue 10 Holz ab");
        quest2.setQuestType(QuestType.FARMING);

        Objective testObjective1 = new Objective();
        testObjective1.setTitle("Objective_1: Kill 10 spiders");
        testObjective1.setTarget(QuestTargetType.SPIDER);
        testObjective1.setAmount(10);

        quest2.setObjectives(List.of(testObjective1));

        Requirement requirement1 = new Requirement();
        requirement1.setType(RequirementType.QUEST);
        requirement1.setQuest("TestQuest1");

        quest2.setRequirements(List.of(requirement1));

        quests.add(quest2);

        Quest quest3 = new Quest();
        quest3.setId("TestQuest3");
        quest3.setName("TestQuest3");
        quest3.setDescription("Baue 10 Holz ab");
        quest3.setQuestType(QuestType.FARMING);

        Objective testObjective2 = new Objective();
        testObjective2.setTitle("Objective_1: Kill 10 spiders");
        testObjective2.setTarget(QuestTargetType.SPIDER);
        testObjective2.setAmount(10);

        quest3.setObjectives(List.of(testObjective2));

        Requirement requirement2 = new Requirement();
        requirement2.setType(RequirementType.QUEST);
        requirement2.setQuest("TestQuest2");

        quest3.setRequirements(List.of(requirement2));

        quests.add(quest3);
    }

    @Test
    void validate_questsWithoutCyclicDependenciesShouldNotThrowException() {
        assertTrue(cyclicDependencyValidator.validateNoCyclicDependencies(quests));
    }

    @Test
    void validate_questsWithCyclicDependenciesShouldNotThrowException() {
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest("TestQuest3");

        quests.getFirst().setRequirements(List.of(requirement));

        assertFalse(cyclicDependencyValidator.validateNoCyclicDependencies(quests));
    }

}
