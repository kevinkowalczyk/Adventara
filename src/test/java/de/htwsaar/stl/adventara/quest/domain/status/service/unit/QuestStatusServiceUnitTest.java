package de.htwsaar.stl.adventara.quest.domain.status.service.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import de.htwsaar.stl.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import de.htwsaar.stl.adventara.quest.infrastructure.status.database.QuestStatusDao;
import de.htwsaar.stl.adventara.quest.infrastructure.status.service.QuestStatusServiceImpl;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class QuestStatusServiceUnitTest {

    @InjectMocks
    QuestStatusServiceImpl questStatusService;

    @Mock
    QuestService questService;

    @Mock
    QuestStatusDao questStatusDao;

    @Mock
    QuestStatusCache questStatusCache;

    @Mock
    DomainEventPublisher eventPublisher;

    @Mock
    Logger logger;

    @Test
    public void getQuestStatus() {
        UUID player = UUID.randomUUID();

        when(questStatusCache.get(player, "Quest-1"))
                .thenReturn(Optional.of(QuestStatus.ACTIVE));

        QuestStatus status = questStatusService.getQuestStatus(player, "Quest-1");

        assertThat(status).isEqualTo(QuestStatus.ACTIVE);
    }

    @Test
    public void getEmptyQuestStatus() {
        UUID player = UUID.randomUUID();

        when(questStatusCache.get(player, "Quest-1"))
                .thenReturn(Optional.empty());

        QuestStatus status = questStatusService.getQuestStatus(player, "Quest-1");
        assertThat(status).isNull();
    }

    @Test
    public void getQuestsWithStatus() {
        UUID player = UUID.randomUUID();

        when(questStatusCache.getAll(player))
                .thenReturn(Map.of(
                        "Quest-1", QuestStatus.COMPLETED,
                        "Quest-2", QuestStatus.COMPLETED,
                        "Quest-3", QuestStatus.UNLOCKED
                ));

        assertThat(questStatusService.getQuestsWithStatus(player, QuestStatus.COMPLETED))
                .containsExactlyInAnyOrder(
                        "Quest-1", "Quest-2"
                );
    }

    @Test
    void getAllFor_ShouldReturnEveryCachedStatusForTheRequestedPlayer() {
        UUID player = UUID.randomUUID();
        var statuses = Map.of("active", QuestStatus.ACTIVE, "done", QuestStatus.COMPLETED);
        when(questStatusCache.getAll(player)).thenReturn(statuses);

        assertThat(questStatusService.getAllFor(player)).containsExactlyInAnyOrderEntriesOf(statuses);
        assertThat(questStatusService.getAllFor(UUID.randomUUID())).isEmpty();
    }

    @Test
    void getQuestsWithStatus_ShouldReturnEmptySet() {
        UUID player = UUID.randomUUID();

        when(questStatusCache.getAll(player))
                .thenReturn(Map.of());

        assertThat(questStatusService.getQuestsWithStatus(
                        player,
                        QuestStatus.ACTIVE
                )
        ).isEmpty();
    }


    @Test
    public void updateStatus() {
        UUID player = UUID.randomUUID();
        QuestStatus status = QuestStatus.ACTIVE;

        questStatusService.updateStatus(player, "Quest-1", status);

        ArgumentCaptor<QuestStatusUpdatedEvent> captor = ArgumentCaptor.forClass(QuestStatusUpdatedEvent.class);

        verify(eventPublisher).publish(captor.capture());

        assertThat(captor.getValue().getPlayer()).isEqualTo(player);
        assertThat(captor.getValue().getNewStatus()).isEqualTo(status);
        assertThat(captor.getValue().getQuestKey()).isEqualTo("Quest-1");
    }

    @Test
    void addMissingQuests_ShouldInsertIntoDaoAndCache() {
        UUID player = UUID.randomUUID();

        Quest quest1 = new Quest();
        quest1.setId("Quest-1");
        quest1.setName("Quest-1");

        Quest quest2 = new Quest();
        quest2.setId("Quest-2");
        quest2.setName("Quest-2");

        List<Quest> quests = List.of(quest1, quest2);

        questStatusService.addMissingQuests(player, quests);

        verify(questStatusDao)
                .insertQuestStatuses(player, quests);

        verify(questStatusCache)
                .put(player, "Quest-1", QuestStatus.LOCKED);

        verify(questStatusCache)
                .put(player, "Quest-2", QuestStatus.LOCKED);
    }

    @Test
    void empty_ShouldClearDatabaseAndCache() {
        // Act
        questStatusService.empty();

        // Assert
        var order = inOrder(questStatusDao, questStatusCache);
        order.verify(questStatusDao).clearAllQuestStatuses();
        order.verify(questStatusCache).empty();
    }

    @Test
    void isActive_ShouldDistinguishActiveFromOtherStatuses() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        when(questStatusCache.get(playerId, "active_quest"))
                .thenReturn(Optional.of(QuestStatus.ACTIVE));
        when(questStatusCache.get(playerId, "ready_quest"))
                .thenReturn(Optional.of(QuestStatus.READY));

        // Act
        boolean active = questStatusService.isActive(playerId, "active_quest");
        boolean ready = questStatusService.isActive(playerId, "ready_quest");
        boolean unknown = questStatusService.isActive(playerId, "missing_quest");

        // Assert
        assertThat(active).as("an active quest should be recognized").isTrue();
        assertThat(ready).as("a ready quest should no longer be active").isFalse();
        assertThat(unknown).as("a missing quest should not be active").isFalse();
    }

    @Test
    void findMissingQuests_ShouldReturnOnlyDefinitionsAbsentFromCache() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest existingQuest = new Quest();
        existingQuest.setId("existing_quest");
        Quest missingQuest = new Quest();
        missingQuest.setId("missing_quest");
        when(questStatusCache.getAll(playerId))
                .thenReturn(Map.of(existingQuest.getId(), QuestStatus.ACTIVE));
        when(questService.getPlayableQuests())
                .thenReturn(Map.of(existingQuest.getId(), existingQuest, missingQuest.getId(), missingQuest));

        // Act
        var missing = questStatusService.findMissingQuests(playerId);

        // Assert
        assertThat(missing)
                .as("existing quest statuses should not be initialized again")
                .containsExactly(missingQuest);
    }
}
