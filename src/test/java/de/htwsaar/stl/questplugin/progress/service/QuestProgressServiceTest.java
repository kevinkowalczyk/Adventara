package de.htwsaar.stl.questplugin.progress.service;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.events.progress.HandleProgressEvent;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;

import de.htwsaar.stl.questplugin.quest.service.QuestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
class QuestProgressServiceTest {

    @Autowired
    QuestProgressService questProgressService;
    @Autowired
    EventBus eventBus;
    @Autowired
    QuestService questService;
    UUID player;

//    @BeforeEach
//    void setUp() {
//        player = UUID.randomUUID();
//    }
//
//    @Test
//    void acceptingQuestCreatesTrackerForPlayer() {
//        Quest quest = questService.getQuest("TestQuest-1");
//
//        questProgressService.createProgress(player, quest.getName());
//        assertNotNull(questProgressService.getTracker(player, quest.getName()));
//    }
//
//    @Test
//    void handleProgressIncreasesProgressInAllActiveQuests() {
//        Quest quest = questService.getQuest("TestQuest-1");
//        Quest quest2 = questService.getQuest("TestQuest-2");
//
//        questProgressService.createProgress(player, quest.getName());
//        questProgressService.createProgress(player, quest2.getName());
//
//        eventBus.post(new HandleProgressEvent(player, QuestTargetType.WOOD));
//
//        assertEquals(1, questProgressService.getTracker(player, quest.getName()).
//                getObjectiveProgressList().getFirst().getCurrentProgress());
//
//        assertEquals(1, questProgressService.getTracker(player, quest2.getName()).
//                getObjectiveProgressList().getFirst().getCurrentProgress());
//    }

}