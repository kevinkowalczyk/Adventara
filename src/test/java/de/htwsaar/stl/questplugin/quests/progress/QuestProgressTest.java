package de.htwsaar.stl.questplugin.quests.progress;

import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class QuestProgressTest {

    @Test
    void questProgressAlwaysStartsWithZeroProgressAndIsNotComplete() {
        QuestProgressImpl progress = new QuestProgressImpl(10); // TargetAmount:kill 10 mops
        assertEquals(0, progress.getCurrentProgress()); //starts at 0
        assertFalse(progress.isCompleted());
    }

    @Test
    void incrementRaisesProgressCurrentByOne() {
        QuestProgressImpl progress = new QuestProgressImpl(10);
        progress.increment();
        assertEquals(1, progress.getCurrentProgress());
    }

    @Test
    void incrementDoesNotIncreaseTargetAmount() {
        // progress increment stops when target amount is reached
        QuestProgressImpl progress = new QuestProgressImpl(2);
        progress.increment();
        progress.increment();
        progress.increment();
        assertEquals(2, progress.getCurrentProgress());
    }
}


