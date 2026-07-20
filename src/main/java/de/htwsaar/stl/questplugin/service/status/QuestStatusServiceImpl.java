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
    private final QuestStatusCache questStatusCache;
    private final EventBus eventBus;
    private final Logger logger;


    @PostConstruct
    private void init() {
        eventBus.register(this);
    }


    @Override
    public void empty() {
        questStatusDao.clearAllQuestStatuses();
        questStatusCache.empty();
    }


    @Override
    public QuestStatus getQuestStatus(UUID player, String questName) {
        return questStatusCache
                .get(player, questName)
                .orElse(null);
    }


    @Override
    public Set<String> getQuestsWithStatus(UUID player, QuestStatus status) {
        return questStatusCache.getAll(player)
                .entrySet()
                .stream()
                .filter(entry -> entry.getValue() == status)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    @Override
    public void updateStatus(UUID player, String questName, QuestStatus status) {

        logger.info(() ->
                "Quest status update: "
                        + questName
                        + " -> "
                        + status
        );

        questStatusCache.put(player, questName, status);

        questStatusDao.setQuestStatus(player, questName, status);

        eventBus.post(new QuestStatusUpdatedEvent(player, questName, status));
    }

    private void loadPlayer(UUID player) {

        Set<QuestStatusSqlRecord> records = questStatusDao.getQuestStatuses(player);

        Map<String, QuestStatus> statuses = records.stream()
                        .collect(Collectors.toMap(
                                QuestStatusSqlRecord::questName,
                                QuestStatusSqlRecord::questStatus
                        ));

        questStatusCache.putAll(player, statuses);
    }

    private void syncPlayerQuests(UUID player) {

        Map<String, Quest> quests = questService.getAllQuests();

        Set<String> cachedQuests = questStatusCache
                        .getAll(player)
                        .keySet();


        List<Quest> missingQuests = quests.values()
                        .stream()
                        .filter(q ->
                                !cachedQuests.contains(q.getName()))
                        .toList();

        if (missingQuests.isEmpty()) {
            return;
        }

        // create missing database entries
        questStatusDao.insertQuestStatuses(player, missingQuests);

        // update cache
        missingQuests.forEach(q ->
                questStatusCache.put(player, q.getName(), QuestStatus.LOCKED)
        );
    }


    private void unlockQuests(UUID player) {
        Set<String> completed = getQuestsWithStatus(player, QuestStatus.COMPLETED);

        getQuestsWithStatus(player, QuestStatus.LOCKED)
                .stream()
                .filter(q -> hasCompletedRequirements(q, completed))
                .forEach(q ->
                        updateStatus(player, q, QuestStatus.UNLOCKED)
                );
    }

    private boolean hasCompletedRequirements(String quest, Set<String> completed) {
        return completed.containsAll(
                questService.getRequirements(quest)
        );
    }

    private void sendAllQuests(UUID player) {

        Map<String, Quest> quests = questService.getAllQuests();

        Map<String, QuestStatus> statuses = questStatusCache.getAll(player);

        eventBus.post(new SendAllQuestsEvent(player, quests, statuses));
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void onPlayerJoined(PlayerJoinedEvent event) {

        UUID player = event.getPlayer();

        loadPlayer(player);

        syncPlayerQuests(player);

        unlockQuests(player);

        sendAllQuests(player);
    }


    @Subscribe
    @SuppressWarnings("unused")
    private void onUpdateQuestStatus(UpdateQuestStatusEvent event) {

        UUID player = event.getPlayer();
        String quest = event.getQuest();

        QuestStatus current = getQuestStatus(player, quest);

        if (current == null) {
            return;
        }

        switch (current) {
            case UNLOCKED -> updateStatus(player, quest, QuestStatus.ACTIVE);
            case READY -> {
                updateStatus(player, quest, QuestStatus.COMPLETED);
                unlockQuests(player);
            }
            default -> { /* do nothing */}
        }
        sendAllQuests(player);
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void onChangeQuestStatus(ChangeQuestStatusEvent event) {
        updateStatus(event.getPlayer(),
                event.getQuestName(),
                event.getQuestStatus()
        );

        if (event.getQuestStatus() == QuestStatus.COMPLETED) {
            unlockQuests(event.getPlayer());
        }
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void onRequestAllQuests(RequestAllQuestsEvent event) {
        sendAllQuests(event.getPlayer());
    }
}