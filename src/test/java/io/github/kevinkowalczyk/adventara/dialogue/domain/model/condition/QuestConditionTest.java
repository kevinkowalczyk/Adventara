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
    void isMet_ShouldAcceptAnyOfTheListedStatusesAndTreatMissingQuestsAsLocked() {
        var open = new QuestCondition(QuestId.of("harvest"), Set.of(QuestStatus.LOCKED, QuestStatus.UNLOCKED));

        assertThat(open.isMet(with(Map.of()))).isTrue();
        assertThat(open.isMet(with(Map.of(QuestId.of("harvest"), QuestStatus.UNLOCKED)))).isTrue();
        assertThat(open.isMet(with(Map.of(QuestId.of("harvest"), QuestStatus.ACTIVE)))).isFalse();
    }

    @Test
    void constructor_ShouldRejectAnEmptyStatusList() {
        assertThatThrownBy(() -> new QuestCondition(QuestId.of("harvest"), Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
