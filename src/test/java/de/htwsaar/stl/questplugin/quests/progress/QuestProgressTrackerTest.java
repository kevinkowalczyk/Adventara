package de.htwsaar.stl.questplugin.quests.progress;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestTargetType;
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


}