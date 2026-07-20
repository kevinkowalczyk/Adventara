package de.htwsaar.stl.questplugin.service.status;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.database.status.QuestStatusDao;
import de.htwsaar.stl.questplugin.database.status.QuestStatusSqlRecord;
import de.htwsaar.stl.questplugin.events.*;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.service.quest.QuestService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
class QuestStatusServiceImpl implements QuestStatusService {

    private final QuestStatusDao questStatusDao;
    private final QuestService questService;
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    private final EventBus eventBus;
    private final Logger logger;
    private final QuestStatusCache questStatusCache;

    @PostConstruct
    private void postConstruct() {
        eventBus.register(this);
    }

    @Override
    public void empty() {
        questStatusDao.clearAllQuestStatuses();
        questStatusCache.empty();
    }

    @Override
    public QuestStatus getQuestStatus(UUID player, String quest) {
        return questStatusCache.get(player, quest).orElse(null);
    }

    @Override
    public Set<String> getQuestsWithStatus(UUID player, QuestStatus questStatus) {
        return questStatusCache.getAll(player).entrySet().stream()
                .filter(e -> e.getValue() == questStatus)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    private void updateStatus(UUID player, String questName, QuestStatus questStatus) {
        questStatusCache.put(player, questName, questStatus);
        questStatusDao.setQuestStatus(player, questName, questStatus);
        eventBus.post(new QuestStatusUpdatedEvent(player, questName, questStatus));
    }

    // sends all Quests and QuestStatuses
    private void sendAllQuests(UUID player) {
        Map<String, Quest> quests = questService.getAllQuests();

        final Map<String, QuestStatus> questStatuses = new HashMap<>();
        quests.keySet().forEach(questName ->
            questStatuses.put(questName, getQuestStatus(player, questName)));

        eventBus.post(new SendAllQuestsEvent(player, quests, questStatuses));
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


    @Subscribe
    @SuppressWarnings("unused")
    private void onPlayerJoined(PlayerJoinedEvent event) {
        UUID player = event.getPlayer();

        if (questStatusCache.getAll(player).isEmpty()) {
            Map<String, QuestStatus> loaded = questStatusDao.getQuestStatuses(player).stream()
                    .collect(Collectors.toMap(
                            QuestStatusSqlRecord::questName,
                            QuestStatusSqlRecord::questStatus
                    ));
            questStatusCache.putAll(player, loaded);
        }

        syncPlayerQuests(player, questService.getAllQuests());
        unlockQuests(player);
    }

    private void syncPlayerQuests(UUID player, Map<String, Quest> quests) {
        Set<String> existingQuestNames = questStatusCache.getAll(player).keySet();

        quests.keySet().stream()
                .filter(questName -> !existingQuestNames.contains(questName))
                .forEach(questName -> updateStatus(player, questName, QuestStatus.LOCKED));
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