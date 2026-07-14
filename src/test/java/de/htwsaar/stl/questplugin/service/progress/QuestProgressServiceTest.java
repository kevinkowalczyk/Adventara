package de.htwsaar.stl.questplugin.service.progress;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quests.progress.QuestProgressTracker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class QuestProgressServiceTest {

    Quest quest;
    QuestProgressService questProgressService;
    UUID player;


    @BeforeEach
    void setUp() {
        quest = new Quest();
        quest.setName("TestQuest");
        quest.setDescription("Kill spiders");

        Objective objective = new Objective();
        objective.setTitle("Objective_1: Kill 10 spiders");
        objective.setTarget(QuestTargetType.SPIDER);
        objective.setAmount(10);

        quest.setObjectives(List.of(objective));
        player = UUID.randomUUID();;
        questProgressService = new QuestProgressService();


    }

    @Test
    void acceptingQuestCreatesTrackerForPlayer() {
        questProgressService.acceptQuest(player, quest);
        assertNotNull(questProgressService.getTracker(player, quest.getName()));
    }

}