package de.htwsaar.stl.questplugin.service.progress;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.events.HandleProgressEvent;
import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestTargetType;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
class QuestProgressServiceTest {

    Quest quest;
    @Autowired
    QuestProgressService questProgressService;
    UUID player;
    @Autowired
    EventBus eventBus;

    @BeforeEach
    void setUp() {
        quest = new Quest();
        quest.setName("TestQuest 1");
        quest.setDescription("Kill spiders");

        Objective objective = new Objective();
        objective.setTitle("Objective_1: Kill 10 spiders");
        objective.setTarget(QuestTargetType.SPIDER);
        objective.setAmount(10);

        quest.setObjectives(List.of(objective));
        player = UUID.randomUUID();
    }

    @Test
    void acceptingQuestCreatesTrackerForPlayer() {
        questProgressService.acceptQuest(player, quest);
        assertNotNull(questProgressService.getTracker(player, quest.getName()));
    }

    @Test
    void handleProgressIncreasesProgressInAllActiveQuests() {
        Quest quest2 = new Quest();
        quest2.setName("TestQuest 2");
        quest2.setDescription("Kill spiders");

        Objective objective = new Objective();
        objective.setTitle("Objective_1: Kill 15 spiders");
        objective.setTarget(QuestTargetType.SPIDER);
        objective.setAmount(15);
        quest2.setObjectives(List.of(objective));

        questProgressService.acceptQuest(player, quest);
        questProgressService.acceptQuest(player, quest2);

        eventBus.post(new HandleProgressEvent(player, QuestTargetType.SPIDER));

        assertEquals(1, questProgressService.getTracker(player, quest.getName()).
                getObjectiveProgressList().getFirst().getCurrentProgress());

        assertEquals(1, questProgressService.getTracker(player, quest2.getName()).
                getObjectiveProgressList().getFirst().getCurrentProgress());
    }

}