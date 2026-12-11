package io.github.kevinkowalczyk.adventara.quest.domain.log;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestActivatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestUnlockedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.lifecycle.AcceptanceResult;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class QuestLogTest {

    private static final QuestId QUEST = QuestId.of("gather_timber");
    private static final QuestId OTHER = QuestId.of("build_barricade");

    private final UUID player = UUID.randomUUID();

    @Nested
    class Unlock {

        @Test
        void movesLockedQuestToUnlockedAndRecordsStatusThenUnlockedEvent() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.LOCKED);

            // Act
            boolean changed = log.unlock(QUEST);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.UNLOCKED);
            assertThat(log.pullEvents()).satisfiesExactly(
                    event -> assertThat(event).isInstanceOfSatisfying(QuestStatusUpdatedEvent.class,
                            updated -> assertThat(updated.getNewStatus()).isEqualTo(QuestStatus.UNLOCKED)),
                    event -> assertThat(event).isInstanceOfSatisfying(QuestUnlockedEvent.class,
                            unlocked -> assertThat(unlocked.getQuestId()).isEqualTo(QUEST)));
        }

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = {"UNLOCKED", "ACTIVE", "READY", "COMPLETED"})
        void ignoresQuestsThatAreNotLocked(QuestStatus status) {
            // Arrange
            QuestLog log = logWith(QUEST, status);

            // Act
            boolean changed = log.unlock(QUEST);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(QUEST)).contains(status);
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void ignoresUnknownQuest() {
            // Arrange
            QuestLog log = QuestLog.empty(player);

            // Act
            boolean changed = log.unlock(QUEST);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(QUEST)).isEmpty();
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class Activate {

        @Test
        void movesUnlockedQuestToActiveAndRecordsStatusThenActivatedEvent() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.UNLOCKED);

            // Act
            boolean changed = log.activate(QUEST);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.ACTIVE);
            assertThat(log.pullEvents()).satisfiesExactly(
                    event -> assertThat(event).isInstanceOf(QuestStatusUpdatedEvent.class),
                    event -> assertThat(event).isInstanceOfSatisfying(QuestActivatedEvent.class,
                            activated -> assertThat(activated.getQuestId()).isEqualTo(QUEST)));
        }

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = {"LOCKED", "ACTIVE", "READY", "COMPLETED"})
        void ignoresQuestsThatAreNotUnlocked(QuestStatus status) {
            // Arrange
            QuestLog log = logWith(QUEST, status);

            // Act
            boolean changed = log.activate(QUEST);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(QUEST)).contains(status);
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class MarkReady {

        @Test
        void movesActiveQuestToReadyAndRecordsOnlyTheStatusUpdate() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.ACTIVE);

            // Act
            boolean changed = log.markReady(QUEST);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.READY);
            assertThat(log.pullEvents()).singleElement()
                    .isInstanceOfSatisfying(QuestStatusUpdatedEvent.class,
                            updated -> assertThat(updated.getNewStatus()).isEqualTo(QuestStatus.READY));
        }

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = {"LOCKED", "UNLOCKED", "READY", "COMPLETED"})
        void ignoresQuestsThatAreNotActive(QuestStatus status) {
            // Arrange
            QuestLog log = logWith(QUEST, status);

            // Act
            boolean changed = log.markReady(QUEST);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(QUEST)).contains(status);
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class Complete {

        @Test
        void movesReadyQuestToCompletedAndRecordsStatusThenCompletedEvent() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.READY);

            // Act
            boolean changed = log.complete(QUEST);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.COMPLETED);
            assertThat(log.pullEvents()).satisfiesExactly(
                    event -> assertThat(event).isInstanceOf(QuestStatusUpdatedEvent.class),
                    event -> assertThat(event).isInstanceOfSatisfying(QuestCompletedEvent.class,
                            completed -> assertThat(completed.getQuestId()).isEqualTo(QUEST)));
        }

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = {"LOCKED", "UNLOCKED", "ACTIVE", "COMPLETED"})
        void ignoresQuestsThatAreNotReady(QuestStatus status) {
            // Arrange
            QuestLog log = logWith(QUEST, status);

            // Act
            boolean changed = log.complete(QUEST);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(QUEST)).contains(status);
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class InteractionAndAcceptanceQueries {

        @ParameterizedTest
        @CsvSource({
                "LOCKED, ",
                "UNLOCKED, ACTIVE",
                "ACTIVE, ",
                "READY, COMPLETED",
                "COMPLETED, "
        })
        void interactionTargetFollowsPlayerInteractionRules(QuestStatus status, QuestStatus expected) {
            // Arrange
            QuestLog log = logWith(QUEST, status);

            // Act
            Optional<QuestStatus> target = log.interactionTarget(QUEST);

            // Assert
            assertThat(target).isEqualTo(Optional.ofNullable(expected));
        }

        @ParameterizedTest
        @CsvSource({
                "LOCKED, ACCEPTED",
                "UNLOCKED, ACCEPTED",
                "ACTIVE, ALREADY_ACTIVE",
                "READY, ALREADY_READY",
                "COMPLETED, ALREADY_COMPLETED"
        })
        void acceptanceReportsTheStartedStateOfTheQuest(QuestStatus status, AcceptanceResult expected) {
            // Arrange
            QuestLog log = logWith(QUEST, status);

            // Act
            AcceptanceResult result = log.acceptance(QUEST);

            // Assert
            assertThat(result).isEqualTo(expected);
        }

        @Test
        void acceptanceReportsUnknownQuest() {
            // Arrange
            QuestLog log = QuestLog.empty(player);

            // Act
            AcceptanceResult result = log.acceptance(QUEST);

            // Assert
            assertThat(result).isEqualTo(AcceptanceResult.QUEST_NOT_FOUND);
        }
    }

    @Nested
    class AddMissing {

        @Test
        void addsUnknownQuestsAsLockedWithoutEvents() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.ACTIVE);

            // Act
            List<QuestId> added = log.addMissing(List.of(QUEST, OTHER));

            // Assert
            assertThat(added).containsExactly(OTHER);
            assertThat(log.statusOf(OTHER)).contains(QuestStatus.LOCKED);
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.ACTIVE);
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void addsEachQuestOnceWhenTheInputRepeatsIt() {
            // Arrange
            QuestLog log = QuestLog.empty(player);

            // Act
            List<QuestId> added = log.addMissing(List.of(QUEST, QUEST));

            // Assert
            assertThat(added).containsExactly(QUEST);
            assertThat(log.snapshot().statuses()).containsOnlyKeys(QUEST);
        }
    }

    @Nested
    class OverrideStatus {

        @Test
        void setsAnyStatusAndRecordsOnlyTheStatusUpdate() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.LOCKED);

            // Act
            log.overrideStatus(QUEST, QuestStatus.COMPLETED);

            // Assert
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.COMPLETED);
            assertThat(log.pullEvents()).singleElement()
                    .isInstanceOfSatisfying(QuestStatusUpdatedEvent.class,
                            updated -> assertThat(updated.getNewStatus()).isEqualTo(QuestStatus.COMPLETED));
        }

        @Test
        void recordsAnUpdateEvenWhenTheStatusDoesNotChange() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.ACTIVE);

            // Act
            log.overrideStatus(QUEST, QuestStatus.ACTIVE);

            // Assert
            assertThat(log.pullEvents()).singleElement().isInstanceOf(QuestStatusUpdatedEvent.class);
        }
    }

    @Nested
    class PullEvents {

        @Test
        void returnsEventsInRecordingOrderAndClearsThem() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.UNLOCKED);
            log.activate(QUEST);
            log.overrideStatus(OTHER, QuestStatus.LOCKED);

            // Act
            List<?> first = log.pullEvents();
            List<?> second = log.pullEvents();

            // Assert
            assertThat(first).hasSize(3);
            assertThat(first.get(1)).isInstanceOf(QuestActivatedEvent.class);
            assertThat(first.get(2)).isInstanceOf(QuestStatusUpdatedEvent.class);
            assertThat(second).isEmpty();
        }

        @Test
        void keepsFailedTransitionsOutOfTheQueue() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.LOCKED);
            log.activate(QUEST);

            // Act
            log.complete(QUEST);

            // Assert
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class Snapshot {

        @Test
        void copiesTheStatusesOfThePlayer() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.ACTIVE);

            // Act
            PlayerQuestStatuses snapshot = log.snapshot();
            log.overrideStatus(QUEST, QuestStatus.READY);

            // Assert
            assertThat(snapshot.player()).isEqualTo(player);
            assertThat(snapshot.statusOf(QUEST)).contains(QuestStatus.ACTIVE);
        }

        @Test
        void restoresTheStatusesWithoutPendingEvents() {
            // Arrange
            PlayerQuestStatuses saved = new PlayerQuestStatuses(player,
                    Map.of(QUEST, QuestStatus.READY, OTHER, QuestStatus.LOCKED));

            // Act
            QuestLog restored = QuestLog.restore(saved);

            // Assert
            assertThat(restored.player()).isEqualTo(player);
            assertThat(restored.snapshot()).isEqualTo(saved);
            assertThat(restored.questsWithStatus(QuestStatus.LOCKED)).isEqualTo(Set.of(OTHER));
            assertThat(restored.pullEvents()).isEmpty();
        }

        @Test
        void roundTripKeepsEveryStatus() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.COMPLETED);
            log.addMissing(List.of(OTHER));

            // Act
            QuestLog restored = QuestLog.restore(log.snapshot());

            // Assert
            assertThat(restored.snapshot()).isEqualTo(log.snapshot());
        }
    }

    private QuestLog logWith(QuestId questId, QuestStatus status) {
        QuestLog log = QuestLog.empty(player);
        log.overrideStatus(questId, status);
        log.pullEvents();
        return log;
    }
}
