package de.htwsaar.stl.questplugin.quests.progress;

import de.htwsaar.stl.questplugin.progress.model.QuestProgressTracker;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QuestProgressTrackerTest {

    Objective objective;

    @BeforeEach
    void setUp() {
        objective = new Objective();
        objective.setTitle("Objective_1: Kill 10 spiders");
        objective.setTarget(QuestTargetType.SPIDER);
        objective.setAmount(10);


    }

    @Test
    void trackerCreatesOneCounterForOneObjective() {
        QuestProgressTracker tracker = new QuestProgressTracker(List.of(objective));
        assertEquals(1,tracker.getObjectiveProgressList().size());
    }

    @Test
    void trackerCreatesTwoCounterForTwoObjectives() {
        Objective objective2 = new Objective();
        objective2.setTitle("Objective_1: Kill 10 GOBLIN");
        objective2.setTarget(QuestTargetType.GOBLIN);
        objective2.setAmount(10);

        QuestProgressTracker tracker = new QuestProgressTracker(List.of(objective, objective2));

        assertEquals(2,tracker.getObjectiveProgressList().size());
    }

    @Test
    void registerKillWillOnlyIncreaseCounterForTheMatchingObjective() {
        Objective goblins = new Objective();
        goblins.setTitle("Objective_2: Kill 10 goblins");
        goblins.setTarget(QuestTargetType.GOBLIN);
        goblins.setAmount(10);

        QuestProgressTracker tracker = new QuestProgressTracker(List.of(objective, goblins));

        tracker.registerProgress(goblins.getTarget());
        assertEquals(0,tracker.getObjectiveProgressList().get(0).getCurrentProgress());
        assertEquals(1,tracker.getObjectiveProgressList().get(1).getCurrentProgress());
        assertEquals(QuestTargetType.GOBLIN, tracker.getObjectiveProgressList().get(1).getObjective().getTarget());
    }

    @Test
    void isQuestCompletedReturnsTrueWhenAllObjectivesCompleted() {
        Objective goblins = new Objective();
        goblins.setTitle("Objective_2: Kill 10 goblins");
        goblins.setTarget(QuestTargetType.GOBLIN);
        goblins.setAmount(10);

        QuestProgressTracker tracker = new QuestProgressTracker(List.of(objective, goblins));

        for(int i = 0; i < 10; i++) {
            tracker.registerProgress(goblins.getTarget());
            tracker.registerProgress(objective.getTarget());
        }

        assertTrue(tracker.isQuestCompleted());
        assertEquals(10,tracker.getObjectiveProgressList().get(0).getCurrentProgress());
        assertEquals(10,tracker.getObjectiveProgressList().get(1).getCurrentProgress());
    }

    @Test
    void isQuestCompletedReturnsFalseWhenNotAllObjectivesCompleted() {
        Objective goblins = new Objective();
        goblins.setTitle("Objective_2: Kill 10 goblins");
        goblins.setTarget(QuestTargetType.GOBLIN);
        goblins.setAmount(10);

        QuestProgressTracker tracker = new QuestProgressTracker(List.of(objective, goblins));

        assertFalse(tracker.isQuestCompleted());

        for(int i = 0; i < 10; i++) {
            tracker.registerProgress(objective.getTarget());
        }

        assertFalse(tracker.isQuestCompleted());
    }

}