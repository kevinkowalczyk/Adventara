package de.htwsaar.stl.questplugin.quests.service;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.database.questStatus.QuestStatusDao;
import de.htwsaar.stl.questplugin.events.*;
import lombok.RequiredArgsConstructor;
import org.eclipse.sisu.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuestStatusService {

    private final QuestStatusDao questStatusDao;
    private final QuestService questService;
    private final EventBus eventBus;

    @PostConstruct
    public void postConstruct() {
        eventBus.register(this);
    }

    @Subscribe
    private void playerJoined(PlayerJoinedEvent playerJoinedEvent) {
        questStatusDao.addAllQuests(playerJoinedEvent.getUuid(), questService.getAllQuests());
    }

    public void empty() {
        questStatusDao.clearAllQuests();
    }

    public QuestStatus getQuestStatus(UUID player, String quest) {
        questStatusDao.addAllQuests(player, questService.getAllQuests());
        return questStatusDao.getStatus(player, quest);
    }
}
