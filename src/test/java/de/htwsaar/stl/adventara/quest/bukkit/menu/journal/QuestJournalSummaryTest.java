package de.htwsaar.stl.adventara.quest.bukkit.menu.journal;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

class QuestJournalSummaryTest {

    @Test
    void of_ShouldCountReadyAndActiveQuests() {
        assertThat(QuestJournalSummary.of(List.of(
                QuestStatus.READY, QuestStatus.ACTIVE, QuestStatus.ACTIVE,
                QuestStatus.COMPLETED, QuestStatus.LOCKED, QuestStatus.UNLOCKED)).plainLines())
                .containsExactly("1 ready to claim · 2 active");
    }

    @Test
    void of_ShouldSaySoWhenNothingIsInProgress() {
        assertThat(QuestJournalSummary.of(List.of(QuestStatus.COMPLETED)).plainLines())
                .containsExactly(QuestJournalSummary.NOTHING_ACTIVE);
    }
}
