package io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QuestConditionTest {

    private static ConditionContext with(Map<QuestId, QuestStatus> statuses) {
        return new ConditionContext(statuses, List.of(), Map.of());
    }

    @Test
    void acceptsAnyOfTheListedStatusesAndTreatsMissingQuestsAsLocked() {
        // Arrange
        var open = new QuestCondition(QuestId.of("harvest"), Set.of(QuestStatus.LOCKED, QuestStatus.UNLOCKED));

        // Act
        boolean missingQuest = open.isMet(with(Map.of()));
        boolean unlocked = open.isMet(with(Map.of(QuestId.of("harvest"), QuestStatus.UNLOCKED)));
        boolean active = open.isMet(with(Map.of(QuestId.of("harvest"), QuestStatus.ACTIVE)));

        // Assert
        assertThat(missingQuest).isTrue();
        assertThat(unlocked).isTrue();
        assertThat(active).isFalse();
    }

    @Test
    void rejectsAnEmptyStatusList() {
        // Act & Assert
        assertThatThrownBy(() -> new QuestCondition(QuestId.of("harvest"), Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
