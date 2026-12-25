package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.journal;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

class QuestJournalSummaryTest {

    @Test
    void countsReadyAndActiveQuests() {
        // Act
        var summary = QuestJournalSummary.of(List.of(
                QuestStatus.READY, QuestStatus.ACTIVE, QuestStatus.ACTIVE,
                QuestStatus.COMPLETED, QuestStatus.LOCKED, QuestStatus.UNLOCKED)).plainLines();

        // Assert
        assertThat(summary).containsExactly("1 ready to claim · 2 active");
    }

    @Test
    void saysSoWhenNothingIsInProgress() {
        // Act
        var summary = QuestJournalSummary.of(List.of(QuestStatus.COMPLETED)).plainLines();

        // Assert
        assertThat(summary).containsExactly(QuestJournalSummary.NOTHING_ACTIVE);
    }
}
