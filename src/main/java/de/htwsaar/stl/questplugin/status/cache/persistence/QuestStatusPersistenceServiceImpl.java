package de.htwsaar.stl.questplugin.status.cache.persistence;

import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.status.database.QuestStatusDao;
import de.htwsaar.stl.questplugin.status.database.model.QuestStatusSqlRecord;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuestStatusPersistenceServiceImpl implements QuestStatusPersistenceService {

    private final QuestStatusCache statusCache;
    private final QuestStatusDao statusDao;

    @Override
    public void loadPlayer(UUID player) {
        Map<String, QuestStatus> statuses = statusDao.getQuestStatuses(player)
                .stream()
                .collect(Collectors.toMap(
                        QuestStatusSqlRecord::questName,
                        QuestStatusSqlRecord::questStatus
                ));

        statusCache.putAll(player, statuses);
    }

    @Override
    public void savePlayer(UUID player) {
        Map<String, QuestStatus> statusMap = statusCache.getAll(player);
        statusDao.savePlayer(player, statusMap);
    }

    @Override
    public void saveAll() {
        Map<UUID, Map<String, QuestStatus>> statusMap = statusCache.getAllCached();

        if (statusMap.isEmpty()) {
            return;
        }

        statusMap.forEach(statusDao::savePlayer);
    }

    @Override
    public void unloadPlayer(UUID player) {
        statusCache.remove(player);
    }
}
