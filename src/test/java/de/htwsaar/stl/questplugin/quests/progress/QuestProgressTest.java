package de.htwsaar.stl.questplugin.quests.progress;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class QuestProgressTest {

    @Test
    void questProgressAlwaysStartsWithZeroProgressAndIsNotComplete() {
        QuestProgress progress = new QuestProgress(10); // TargetAmount:kill 10 mops
        assertEquals(0, progress.getCurrentProgress()); //starts at 0
        assertFalse(progress.isCompleted());
    }

    @Test
    void incrementRaisesProgressCurrentByOne() {
        QuestProgress progress = new QuestProgress(10);
        progress.increment();
        assertEquals(1, progress.getCurrentProgress());
    }
}


