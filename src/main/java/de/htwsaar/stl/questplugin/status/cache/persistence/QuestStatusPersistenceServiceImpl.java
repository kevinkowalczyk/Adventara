package de.htwsaar.stl.questplugin.status.cache.persistence;

import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.status.database.QuestStatusDao;
import de.htwsaar.stl.questplugin.status.database.model.QuestStatusSqlRecord;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.exception.DataAccessException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestStatusPersistenceServiceImpl implements QuestStatusPersistenceService {

    private final QuestStatusCache statusCache;
    private final QuestStatusDao statusDao;

    @Qualifier("statusExecutor")
    private final Executor dbExecutor;

    @Override
    public CompletableFuture<Void> loadPlayer(UUID player) {
        return CompletableFuture.runAsync(() -> {
            try {
                Map<String, QuestStatus> statuses = statusDao.getQuestStatuses(player)
                        .stream()
                        .collect(Collectors.toMap(
                                QuestStatusSqlRecord::questName,
                                QuestStatusSqlRecord::questStatus
                        ));

                statusCache.putAll(player, statuses);
            } catch (DataAccessException e) {
                log.error(
                        "Failed to load quest statuses for player {}",
                        player,
                        e);
                throw e;
            }
        }, dbExecutor);
    }

    @Override
    public void savePlayer(UUID player) {
        try {
            Map<String, QuestStatus> statusMap = statusCache.getAll(player);
            statusDao.savePlayer(player, statusMap);
        } catch (DataAccessException e) {
            log.error(
                    "Failed to save quest status for player {}",
                    player,
                    e
            );
        }
    }

    @Override
    public void saveAll() {
        Map<UUID, Map<String, QuestStatus>> statusMap = statusCache.getAllCached();

        if (statusMap.isEmpty()) {
            return;
        }

        statusMap.forEach((player, statuses) -> {
            try {
                statusDao.savePlayer(player, statuses);
            } catch (Exception ex) {
                log.error(
                        "Failed to save quest status for player {}",
                        player,
                        ex
                );
                throw ex;
            }
        });
    }

    @Override
    public void unloadPlayer(UUID player) {
        statusCache.remove(player);
    }
}