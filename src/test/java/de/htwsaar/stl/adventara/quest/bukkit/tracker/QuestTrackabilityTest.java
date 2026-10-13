package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import org.junit.jupiter.api.Test;

class QuestTrackabilityTest {

    @Test
    void activeAndReadyQuestsCanBeTracked() {
        assertThat(QuestTrackerService.isTrackableStatus(QuestStatus.ACTIVE)).isTrue();
        assertThat(QuestTrackerService.isTrackableStatus(QuestStatus.READY)).isTrue();
    }

    @Test
    void otherQuestStatusesCannotBeTracked() {
        assertThat(QuestTrackerService.isTrackableStatus(QuestStatus.LOCKED)).isFalse();
        assertThat(QuestTrackerService.isTrackableStatus(QuestStatus.UNLOCKED)).isFalse();
        assertThat(QuestTrackerService.isTrackableStatus(QuestStatus.COMPLETED)).isFalse();
    }
}
