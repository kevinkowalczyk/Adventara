package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.cyclic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequirementConfig;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class CyclicDependencyValidatorTest {

    List<QuestConfig> quests;
    CyclicDependencyValidator cyclicDependencyValidator = new CyclicDependencyValidatorImpl();

    @BeforeEach
    void setUp() {
        quests = new ArrayList<>();

        QuestConfig quest = new QuestConfig();
        quest.setId("TestQuest1");
        quest.setName("TestQuest1");
        quest.setDescription("Baue 10 Holz ab");
        quest.setQuestType(QuestType.FARMING);

        ObjectiveConfig testObjective = new ObjectiveConfig();
        testObjective.setTitle("Objective_1: Kill 10 spiders");
        testObjective.setType(ObjectiveType.ENTITY_KILL);
        testObjective.setTarget("minecraft:spider");
        testObjective.setAmount(10);

        quest.setObjectives(List.of(testObjective));

        quests.add(quest);

        QuestConfig quest2 = new QuestConfig();
        quest2.setId("TestQuest2");
        quest2.setName("TestQuest2");
        quest2.setDescription("Baue 10 Holz ab");
        quest2.setQuestType(QuestType.FARMING);

        ObjectiveConfig testObjective1 = new ObjectiveConfig();
        testObjective1.setTitle("Objective_1: Kill 10 spiders");
        testObjective1.setType(ObjectiveType.ENTITY_KILL);
        testObjective1.setTarget("minecraft:spider");
        testObjective1.setAmount(10);

        quest2.setObjectives(List.of(testObjective1));

        RequirementConfig requirement1 = new RequirementConfig();
        requirement1.setType(RequirementType.QUEST);
        requirement1.setQuest("TestQuest1");

        quest2.setRequirements(List.of(requirement1));

        quests.add(quest2);

        QuestConfig quest3 = new QuestConfig();
        quest3.setId("TestQuest3");
        quest3.setName("TestQuest3");
        quest3.setDescription("Baue 10 Holz ab");
        quest3.setQuestType(QuestType.FARMING);

        ObjectiveConfig testObjective2 = new ObjectiveConfig();
        testObjective2.setTitle("Objective_1: Kill 10 spiders");
        testObjective2.setType(ObjectiveType.ENTITY_KILL);
        testObjective2.setTarget("minecraft:spider");
        testObjective2.setAmount(10);

        quest3.setObjectives(List.of(testObjective2));

        RequirementConfig requirement2 = new RequirementConfig();
        requirement2.setType(RequirementType.QUEST);
        requirement2.setQuest("TestQuest2");

        quest3.setRequirements(List.of(requirement2));

        quests.add(quest3);
    }

    @Test
    void acceptsQuestsWithoutCyclicDependencies() {
        // Act
        boolean valid = cyclicDependencyValidator.validateNoCyclicDependencies(quests);

        // Assert
        assertTrue(valid);
    }

    @Test
    void rejectsQuestsWithCyclicDependencies() {
        // Arrange
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest("TestQuest3");
        quests.getFirst().setRequirements(List.of(requirement));

        // Act
        boolean valid = cyclicDependencyValidator.validateNoCyclicDependencies(quests);

        // Assert
        assertFalse(valid);
    }

}
