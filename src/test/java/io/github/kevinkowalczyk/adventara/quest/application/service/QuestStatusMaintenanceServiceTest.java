package io.github.kevinkowalczyk.adventara.quest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class QuestStatusMaintenanceServiceTest {

    private final UUID player = UUID.randomUUID();
    private final InMemoryQuestLogRepository store = new InMemoryQuestLogRepository();
    private final QuestStatusRepository repository = mock(QuestStatusRepository.class);
    private final DomainEventPublisher eventPublisher = mock(DomainEventPublisher.class);
    private final QuestStatusMaintenanceService service = new QuestStatusMaintenanceService(
            InMemoryQuestDefinitions.catalogOf(List.of(
                    quest("known_quest", false),
                    quest("new_quest", false),
                    quest("retired_quest", true))),
            store,
            repository,
            new QuestStatusWriter(store, eventPublisher));

    @Nested
    class InitializeMissing {

        @Test
        void persistsAndCachesLockedStatusForUnknownPlayableQuestsOnly() {
            // Arrange
            store.put(player, QuestId.of("known_quest"), QuestStatus.ACTIVE);

            // Act
            service.initializeMissing(player);

            // Assert
            @SuppressWarnings("unchecked")
            ArgumentCaptor<Collection<QuestId>> inserted = ArgumentCaptor.forClass(Collection.class);
            verify(repository).insertInitial(eq(player), inserted.capture());
            assertThat(new ArrayList<>(inserted.getValue())).containsExactly(QuestId.of("new_quest"));
            assertThat(store.getAll(player).statuses())
                    .containsEntry(QuestId.of("known_quest"), QuestStatus.ACTIVE)
                    .containsEntry(QuestId.of("new_quest"), QuestStatus.LOCKED)
                    .doesNotContainKey(QuestId.of("retired_quest"));
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void skipsRepositoryWhenNothingIsMissing() {
            // Arrange
            store.put(player, QuestId.of("known_quest"), QuestStatus.ACTIVE);
            store.put(player, QuestId.of("new_quest"), QuestStatus.LOCKED);

            // Act
            service.initializeMissing(player);

            // Assert
            verify(repository, never()).insertInitial(any(), any());
        }
    }

    @Nested
    class ForceStatus {

        @Test
        void writesStatusAndPublishesUpdate() {
            // Act
            boolean changed = service.forceStatus(player, QuestId.of("known_quest"), QuestStatus.READY);

            // Assert
            assertThat(changed).isTrue();
            assertThat(store.get(player, QuestId.of("known_quest"))).contains(QuestStatus.READY);
            ArgumentCaptor<QuestStatusUpdatedEvent> event = ArgumentCaptor.forClass(QuestStatusUpdatedEvent.class);
            verify(eventPublisher).publish(event.capture());
            assertThat(event.getValue().getPlayer()).isEqualTo(player);
            assertThat(event.getValue().getQuestId()).isEqualTo(QuestId.of("known_quest"));
            assertThat(event.getValue().getNewStatus()).isEqualTo(QuestStatus.READY);
        }

        @Test
        void rejectsUnknownQuest() {
            // Act
            boolean changed = service.forceStatus(player, QuestId.of("missing_quest"), QuestStatus.READY);

            // Assert
            assertThat(changed).isFalse();
            assertThat(store.getAll(player).statuses()).isEmpty();
            verifyNoInteractions(eventPublisher);
        }
    }

    private static Quest quest(String key, boolean deprecated) {
        return Quest.builder()
                .id(QuestId.of(key))
                .deprecated(deprecated)
                .build();
    }
}
