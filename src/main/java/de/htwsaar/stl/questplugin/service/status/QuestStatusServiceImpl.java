package de.htwsaar.stl.questplugin.service.status;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.database.quest.status.QuestStatusDao;
import de.htwsaar.stl.questplugin.events.*;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.service.quest.QuestServiceImpl;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.logging.Logger;

@Slf4j
@Service
@RequiredArgsConstructor
class QuestStatusServiceImpl implements QuestStatusService {

    private final QuestStatusDao questStatusDao;
    private final QuestServiceImpl questService;
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    private final EventBus eventBus;
    private final Logger logger;

    @PostConstruct
    private void postConstruct() {
        eventBus.register(this);
    }

    @Override
    public void empty() {
        questStatusDao.clearAllQuestStatuses();
    }

    @Override
    public QuestStatus getQuestStatus(UUID player, String quest) {
        return questStatusDao.getQuestStatus(player, quest);
    }

    @Override
    public Set<String> getQuestsWithStatus(UUID player, QuestStatus questStatus) {
        return questStatusDao.getQuestWithStatus(player, questStatus);
    }

    private void syncPlayerQuests(UUID player, Map<String, Quest> quests) {
         List<Quest> missingQuests = questStatusDao.getMissingQuestNames(player, quests.keySet())
                 .stream()
                 .map(quests::get)
                 .filter(Objects::nonNull)
                 .toList();

        questStatusDao.insertQuestStatuses(player, missingQuests);
        unlockQuests(player);
    }

    @Subscribe
    private void requestAllQuests(RequestAllQuestsEvent requestAllQuestsEvent) {
        Map<String, Quest> quests = questService.getAllQuests();
        UUID player = requestAllQuestsEvent.getPlayer();

        final Map<String, QuestStatus> questStatuses = new HashMap<>();
        quests.keySet().forEach(questName -> {
            questStatuses.put(questName, getQuestStatus(player, questName));
        });

        eventBus.post(new SendAllQuestsEvent(player, quests, questStatuses));
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void updateQuestStatus(ChangeQuestStatusEvent changeQuestStatusEvent) {
        questStatusDao.setQuestStatus(changeQuestStatusEvent.getPlayer(), changeQuestStatusEvent.getQuestName(), changeQuestStatusEvent.getQuestStatus());
        // if the quest is now completed, unlock other quests that may have this quest as a requirement.
        if (changeQuestStatusEvent.getQuestStatus() == QuestStatus.COMPLETED) {
            unlockQuests(changeQuestStatusEvent.getPlayer());
        }
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void acceptQuest(AcceptQuestEvent acceptQuestEvent) {
        String quest =  acceptQuestEvent.getQuest();
        UUID player = acceptQuestEvent.getPlayer();
        QuestStatus status = getQuestStatus(player, quest);

        if (status == QuestStatus.UNLOCKED) {
            questStatusDao.setQuestStatus(player, quest, QuestStatus.ACTIVE);
        }
    }

    private void readyQuest(UUID player, String quest) {
        QuestStatus status = getQuestStatus(player, quest);

        if (status == QuestStatus.ACTIVE) {
            questStatusDao.setQuestStatus(player, quest, QuestStatus.READY);
        }
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void completeQuest(AcceptQuestEvent acceptQuestEvent) {
        String quest =  acceptQuestEvent.getQuest();
        UUID player = acceptQuestEvent.getPlayer();
        QuestStatus status = getQuestStatus(player, quest);

        if (status == QuestStatus.READY) {
            questStatusDao.setQuestStatus(player, quest, QuestStatus.COMPLETED);
        }
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void playerJoined(PlayerJoinedEvent playerJoinedEvent) {
        syncPlayerQuests(playerJoinedEvent.getUuid(), questService.getAllQuests());
    }


    private void unlockQuests(UUID player) {
        final Set<String> completed = getQuestsWithStatus(player, QuestStatus.COMPLETED);
        final Set<String> locked = getQuestsWithStatus(player, QuestStatus.LOCKED);

        locked.stream()
                .filter(quest -> hasCompletedRequirements(quest, completed))
                .forEach(quest -> questStatusDao.setQuestStatus(player, quest, QuestStatus.UNLOCKED));
    }

    private boolean hasCompletedRequirements(String questName, Set<String> completed) {
        Collection<String> requirements = questService.getRequirements(questName);
        return completed.containsAll(requirements);
    }
}