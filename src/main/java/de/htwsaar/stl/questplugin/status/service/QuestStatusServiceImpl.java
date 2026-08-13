package de.htwsaar.stl.questplugin.status.service;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.status.QuestStatusUpdatedEvent;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.status.database.QuestStatusDao;
import de.htwsaar.stl.questplugin.status.database.model.QuestStatusSqlRecord;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuestStatusServiceImpl implements QuestStatusService {

    private final QuestService questService;
    private final QuestStatusDao questStatusDao;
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
    public void saveAll() {
        Map<UUID, Map<String, QuestStatus>> statusMap = questStatusCache.getAllCached();
        logger.info("Saving all quest status to database..." + statusMap);
        logger.info("Players in cache: " + statusMap.size());

        if (statusMap.isEmpty()) {
            return;
        }

        statusMap.forEach(questStatusDao::savePlayer);
    }

    @Override
    public void removePlayerAndSave(UUID player) {
        Map<String, QuestStatus> statusMap = questStatusCache.remove(player);

        if (statusMap.isEmpty()) {
            return;
        }

        questStatusDao.savePlayer(player, statusMap);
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
                .filter(e -> e.getValue() == status)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    @Override
    public void updateStatus(UUID player, String questName, QuestStatus status) {

        logger.fine(() ->
                "Quest status update: "
                        + questName
                        + " -> "
                        + status
        );

        questStatusCache.put(player, questName, status);

        // Send Notification
        eventBus.post(new QuestStatusUpdatedEvent(
                player,
                questName,
                status
                )
        );
    }

    @Override
    public void loadPlayer(UUID player) {
        Map<String, QuestStatus> statuses = questStatusDao.getQuestStatuses(player)
                .stream()
                .collect(Collectors.toMap(
                        QuestStatusSqlRecord::questName,
                        QuestStatusSqlRecord::questStatus
                ));

        questStatusCache.putAll(player, statuses);
    }

    @Override
    public void addMissingQuests(UUID player, Collection<Quest> quests) {
        questStatusDao.insertQuestStatuses(player, quests);

        quests.forEach(q ->
                questStatusCache.put(player, q.getName(), QuestStatus.LOCKED)
        );
    }

    @Override
    public Collection<Quest> findMissingQuests(UUID player) {
        Set<String> existing = questStatusCache.getAll(player).keySet();

        return questService.getAllQuests()
                .values()
                .stream()
                .filter(q -> !existing.contains(q.getName()))
                .toList();
    }
}