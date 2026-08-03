package de.htwsaar.stl.questplugin.status.service.unit;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.status.QuestStatusUpdatedEvent;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.status.database.QuestStatusDao;
import de.htwsaar.stl.questplugin.status.database.model.QuestStatusSqlRecord;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import de.htwsaar.stl.questplugin.status.service.QuestStatusServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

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
    EventBus eventBus;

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

        verify(eventBus).post(captor.capture());

        assertThat(captor.getValue().getPlayer()).isEqualTo(player);
        assertThat(captor.getValue().getNewStatus()).isEqualTo(status);
        assertThat(captor.getValue().getQuestName()).isEqualTo("Quest-1");
    }

    @Test
    void addMissingQuests_ShouldInsertIntoDaoAndCache() {
        UUID player = UUID.randomUUID();

        Quest quest1 = new Quest();
        quest1.setName("Quest-1");

        Quest quest2 = new Quest();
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
    void loadPlayer_ShouldLoadStatusesIntoCache() {
        UUID player = UUID.randomUUID();

        when(questStatusDao.getQuestStatuses(player))
                .thenReturn(Set.of(
                        new QuestStatusSqlRecord(player,"Quest-1", QuestStatus.ACTIVE, QuestTargetType.GOBLIN),
                        new QuestStatusSqlRecord(player, "Quest-2", QuestStatus.COMPLETED, QuestTargetType.GOBLIN)
                ));

        questStatusService.loadPlayer(player);

        verify(questStatusCache).putAll(
                eq(player),
                eq(Map.of(
                        "Quest-1", QuestStatus.ACTIVE,
                        "Quest-2", QuestStatus.COMPLETED
                ))
        );
    }
}