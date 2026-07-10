package de.htwsaar.stl.questplugin.quests.service;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.database.quest.status.QuestStatusDao;
import de.htwsaar.stl.questplugin.events.*;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import lombok.RequiredArgsConstructor;
import org.eclipse.sisu.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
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

    public void syncPlayerQuests(UUID player, Map<String, Quest> quests) {
         List<Quest> missingQuests = questStatusDao.getMissingQuestNames(player, quests.keySet())
                 .stream()
                 .map(quests::get)
                 .toList();

        questStatusDao.insertQuestStatuses(player, missingQuests);
    }

    @Subscribe
    private void playerJoined(PlayerJoinedEvent playerJoinedEvent) {
        syncPlayerQuests(playerJoinedEvent.getUuid(), questService.getAllQuests());
    }

    public void empty() {
        questStatusDao.clearAllQuestStatuses();
    }

    public QuestStatus getQuestStatus(UUID player, String quest) {
        return questStatusDao.getQuestStatus(player, quest);
    }
}
