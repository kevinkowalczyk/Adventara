package io.github.kevinkowalczyk.adventara.quest.domain.lifecycle;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QuestTransitionsTest {

    @Nested
    class Next {

        @ParameterizedTest(name = "{0} -> {1}")
        @CsvSource(nullValues = "NONE", value = {
                "LOCKED, UNLOCKED",
                "UNLOCKED, ACTIVE",
                "ACTIVE, READY",
                "READY, COMPLETED",
                "COMPLETED, NONE"
        })
        void movesExactlyOneStatusForward(QuestStatus current, QuestStatus expected) {
            // Act
            Optional<QuestStatus> next = QuestTransitions.next(current);

            // Assert
            assertThat(next).isEqualTo(Optional.ofNullable(expected));
        }
    }

    @Nested
    class IsAllowed {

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
        void acceptsOnlyTheDirectSuccessor(QuestStatus from, QuestStatus to, boolean allowed) {
            // Act
            boolean result = QuestTransitions.isAllowed(from, to);

            // Assert
            assertThat(result).isEqualTo(allowed);
        }
    }

    @Nested
    class InteractionTarget {

        @ParameterizedTest(name = "{0} -> {1}")
        @CsvSource(nullValues = "NONE", value = {
                "LOCKED, NONE",
                "UNLOCKED, ACTIVE",
                "ACTIVE, NONE",
                "READY, COMPLETED",
                "COMPLETED, NONE"
        })
        void acceptsUnlockedAndHandsInReadyQuests(QuestStatus current, QuestStatus expected) {
            // Act
            Optional<QuestStatus> target = QuestTransitions.interactionTarget(current);

            // Assert
            assertThat(target).isEqualTo(Optional.ofNullable(expected));
        }
    }

    @Nested
    class Acceptance {

        @ParameterizedTest(name = "{0} -> {1}")
        @CsvSource({
                "LOCKED, ACCEPTED",
                "UNLOCKED, ACCEPTED",
                "ACTIVE, ALREADY_ACTIVE",
                "READY, ALREADY_READY",
                "COMPLETED, ALREADY_COMPLETED"
        })
        void startsLockedAndUnlockedQuestsOnly(QuestStatus current, AcceptanceResult expected) {
            // Act
            AcceptanceResult result = QuestTransitions.acceptance(current);

            // Assert
            assertThat(result).isEqualTo(expected);
        }
    }
}
