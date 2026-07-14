package de.htwsaar.stl.questplugin.service.status;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.database.quest.status.QuestStatusDao;
import de.htwsaar.stl.questplugin.events.*;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.service.quest.QuestService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.logging.Logger;

@Service
@RequiredArgsConstructor
class QuestStatusServiceImpl implements QuestStatusService {

    private final QuestStatusDao questStatusDao;
    private final QuestService questService;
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

    // sends all Quests and QuestStatuses
    private void sendAllQuests(UUID player) {
        Map<String, Quest> quests = questService.getAllQuests();

        final Map<String, QuestStatus> questStatuses = new HashMap<>();
        quests.keySet().forEach(questName -> {
            questStatuses.put(questName, getQuestStatus(player, questName));
        });

        eventBus.post(new SendAllQuestsEvent(player, quests, questStatuses));
    }

    private void updateStatus(UUID player, String questName, QuestStatus questStatus) {
        questStatusDao.setQuestStatus(player, questName, questStatus);
        eventBus.post(new QuestStatusUpdatedEvent(player, questName, questStatus));
    }

    private void syncPlayerQuests(UUID player, Map<String, Quest> quests) {
         List<Quest> missingQuests = questStatusDao.getMissingQuestNames(player, quests.keySet())
                 .stream()
                 .map(quests::get)
                 .filter(Objects::nonNull)
                 .toList();

        questStatusDao.insertQuestStatuses(player, missingQuests);
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void onRequestAllQuests(RequestAllQuestsEvent requestAllQuestsEvent) {
        UUID player = requestAllQuestsEvent.getPlayer();
        sendAllQuests(player);
    }

    @Subscribe
    @SuppressWarnings("unused")
    // used for quest status command
    private void onChangeQuestStatus(ChangeQuestStatusEvent changeQuestStatusEvent) {
        updateStatus(changeQuestStatusEvent.getPlayer(), changeQuestStatusEvent.getQuestName(), changeQuestStatusEvent.getQuestStatus());
        // if the quest is now completed, unlock other quests that may have this quest as a requirement.
        if (changeQuestStatusEvent.getQuestStatus() == QuestStatus.COMPLETED) {
            unlockQuests(changeQuestStatusEvent.getPlayer());
        }
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void onUpdateQuestStatus(UpdateQuestStatusEvent acceptQuestEvent) {
        String quest =  acceptQuestEvent.getQuest();
        UUID player = acceptQuestEvent.getPlayer();
        QuestStatus status = getQuestStatus(player, quest);

        switch (status) {
            case UNLOCKED -> updateStatus(player, quest, QuestStatus.ACTIVE); // update status from UNLOCKED to ACTIVE
            case READY -> {
                updateStatus(player, quest, QuestStatus.COMPLETED); // update status from READY to COMPLETED
                unlockQuests(player); // since its now COMPLETED unlock other Quests that depend on it.
            }
            default -> { /* do nothing */ }
        }
        sendAllQuests(player);
    }

//    private void readyQuest(UUID player, String quest) {
//        QuestStatus status = getQuestStatus(player, quest);
//
//        if (status == QuestStatus.ACTIVE) {
//            updateStatus(player, quest, QuestStatus.READY);
//        }
//    }

    @Subscribe
    @SuppressWarnings("unused")
    private void onPlayerJoined(PlayerJoinedEvent playerJoinedEvent) {
        syncPlayerQuests(playerJoinedEvent.getPlayer(), questService.getAllQuests());
        unlockQuests(playerJoinedEvent.getPlayer());
    }


    private void unlockQuests(UUID player) {
        final Set<String> completed = getQuestsWithStatus(player, QuestStatus.COMPLETED);
        final Set<String> locked = getQuestsWithStatus(player, QuestStatus.LOCKED);

        locked.stream()
                .filter(quest -> hasCompletedRequirements(quest, completed))
                .forEach(quest -> updateStatus(player, quest, QuestStatus.UNLOCKED));
    }

    private boolean hasCompletedRequirements(String questName, Set<String> completed) {
        Collection<String> requirements = questService.getRequirements(questName);
        return completed.containsAll(requirements);
    }
}