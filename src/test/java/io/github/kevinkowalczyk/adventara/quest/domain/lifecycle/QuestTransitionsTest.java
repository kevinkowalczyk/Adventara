package io.github.kevinkowalczyk.adventara.quest.domain.lifecycle;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QuestTransitionsTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(nullValues = "NONE", value = {
            "LOCKED, UNLOCKED",
            "UNLOCKED, ACTIVE",
            "ACTIVE, READY",
            "READY, COMPLETED",
            "COMPLETED, NONE"
    })
    void next_ShouldMoveExactlyOneStatusForward(QuestStatus current, QuestStatus expected) {
        assertThat(QuestTransitions.next(current)).isEqualTo(Optional.ofNullable(expected));
    }

    @ParameterizedTest(name = "{0} -> {1}: {2}")
    @CsvSource({
            "LOCKED, UNLOCKED, true",
            "LOCKED, ACTIVE, false",
            "UNLOCKED, ACTIVE, true",
            "ACTIVE, READY, true",
            "ACTIVE, COMPLETED, false",
            "READY, COMPLETED, true",
            "READY, ACTIVE, false",
            "COMPLETED, LOCKED, false",
            "ACTIVE, ACTIVE, false"
    })
    void isAllowed_ShouldOnlyAcceptTheDirectSuccessor(QuestStatus from, QuestStatus to, boolean allowed) {
        assertThat(QuestTransitions.isAllowed(from, to)).isEqualTo(allowed);
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(nullValues = "NONE", value = {
            "LOCKED, NONE",
            "UNLOCKED, ACTIVE",
            "ACTIVE, NONE",
            "READY, COMPLETED",
            "COMPLETED, NONE"
    })
    void interactionTarget_ShouldAcceptUnlockedAndHandInReadyQuests(
            QuestStatus current, QuestStatus expected) {
        assertThat(QuestTransitions.interactionTarget(current)).isEqualTo(Optional.ofNullable(expected));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "LOCKED, ACCEPTED",
            "UNLOCKED, ACCEPTED",
            "ACTIVE, ALREADY_ACTIVE",
            "READY, ALREADY_READY",
            "COMPLETED, ALREADY_COMPLETED"
    })
    void acceptance_ShouldStartLockedAndUnlockedQuests(QuestStatus current, AcceptanceResult expected) {
        assertThat(QuestTransitions.acceptance(current)).isEqualTo(expected);
    }
}
