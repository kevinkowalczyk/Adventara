package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import org.junit.jupiter.api.Test;

class QuestTrackabilityTest {

    @Test
    void activeAndReadyQuestsCanBeTracked() {
        // Act
        boolean active = QuestTrackerService.isTrackableStatus(QuestStatus.ACTIVE);
        boolean ready = QuestTrackerService.isTrackableStatus(QuestStatus.READY);

        // Assert
        assertThat(active).isTrue();
        assertThat(ready).isTrue();
    }

    @Test
    void otherQuestStatusesCannotBeTracked() {
        // Act
        boolean locked = QuestTrackerService.isTrackableStatus(QuestStatus.LOCKED);
        boolean unlocked = QuestTrackerService.isTrackableStatus(QuestStatus.UNLOCKED);
        boolean completed = QuestTrackerService.isTrackableStatus(QuestStatus.COMPLETED);

        // Assert
        assertThat(locked).isFalse();
        assertThat(unlocked).isFalse();
        assertThat(completed).isFalse();
    }
}
