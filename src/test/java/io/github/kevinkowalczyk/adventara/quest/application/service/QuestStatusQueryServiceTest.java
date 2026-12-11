package io.github.kevinkowalczyk.adventara.quest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestStatusQueryServiceTest {

    private final UUID player = UUID.randomUUID();
    private final InMemoryQuestLogRepository store = new InMemoryQuestLogRepository();
    private final QuestStatusQueryService query = new QuestStatusQueryService(store);

    @BeforeEach
    void setUp() {
        store.put(player, QuestId.of("active_quest"), QuestStatus.ACTIVE);
        store.put(player, QuestId.of("done_quest"), QuestStatus.COMPLETED);
        store.put(player, QuestId.of("other_done_quest"), QuestStatus.COMPLETED);
    }

    @Nested
    class StatusOf {

        @Test
        void returnsCachedStatusOrEmpty() {
            // Act
            Optional<QuestStatus> active = query.statusOf(player, QuestId.of("active_quest"));
            Optional<QuestStatus> missing = query.statusOf(player, QuestId.of("missing_quest"));
            Optional<QuestStatus> otherPlayer = query.statusOf(UUID.randomUUID(), QuestId.of("active_quest"));

            // Assert
            assertThat(active).contains(QuestStatus.ACTIVE);
            assertThat(missing).isEmpty();
            assertThat(otherPlayer).isEmpty();
        }
    }

    @Nested
    class AllFor {

        @Test
        void returnsImmutableSnapshotOfThePlayer() {
            // Act
            var snapshot = query.allFor(player).statuses();
            var otherSnapshot = query.allFor(UUID.randomUUID()).statuses();

            // Assert
            assertThat(snapshot).containsOnlyKeys(QuestId.of("active_quest"), QuestId.of("done_quest"), QuestId.of("other_done_quest"));
            assertThat(otherSnapshot).isEmpty();

            // Act & Assert
            assertThatThrownBy(() -> query.allFor(player).statuses().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class KeysWithStatus {

        @Test
        void filtersByStatus() {
            // Act
            var completed = query.keysWithStatus(player, QuestStatus.COMPLETED);
            var ready = query.keysWithStatus(player, QuestStatus.READY);

            // Assert
            assertThat(completed).containsExactlyInAnyOrder(QuestId.of("done_quest"), QuestId.of("other_done_quest"));
            assertThat(ready).isEmpty();
        }
    }

    @Nested
    class IsActive {

        @Test
        void distinguishesActiveFromOtherStatuses() {
            // Act
            boolean activeQuest = query.isActive(player, QuestId.of("active_quest"));
            boolean doneQuest = query.isActive(player, QuestId.of("done_quest"));
            boolean missingQuest = query.isActive(player, QuestId.of("missing_quest"));

            // Assert
            assertThat(activeQuest).isTrue();
            assertThat(doneQuest).isFalse();
            assertThat(missingQuest).isFalse();
        }
    }
}
