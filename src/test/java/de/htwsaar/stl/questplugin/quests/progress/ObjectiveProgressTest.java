package de.htwsaar.stl.questplugin.quests.progress;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestTargetType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ObjectiveProgressTest {

    Objective objective;

    @BeforeEach
    void setUp() {
        objective = new Objective();
        objective.setTitle("Objective_1: Kill 10 spiders");
        objective.setTarget(QuestTargetType.SPIDER);
        objective.setAmount(10);

    }

    @Test
    void objectiveProgressStartsAtZeroAndIsNotCompleted() {

        ObjectiveProgress progress = new ObjectiveProgress(objective);

        assertEquals(0, progress.getCurrentProgress());
        assertFalse(progress.isCompleted());

    }

    @Test
    void incrementShouldRaiseProgressByOne() {
        ObjectiveProgress progress = new ObjectiveProgress(objective);
        progress.increment();
        assertEquals(1, progress.getCurrentProgress());
    }

}