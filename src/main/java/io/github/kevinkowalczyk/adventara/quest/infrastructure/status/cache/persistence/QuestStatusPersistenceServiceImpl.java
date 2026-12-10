package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.persistence;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.QuestStatusDao;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.model.QuestStatusSqlRecord;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.exception.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestStatusPersistenceServiceImpl implements QuestStatusPersistenceService {

    private final QuestStatusCache statusCache;
    private final QuestStatusDao statusDao;

    private final DatabaseWorker worker;

    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        return worker.submit(() -> {
            try {
                Map<QuestId, QuestStatus> statuses = statusDao.getQuestStatuses(player)
                        .stream()
                        .collect(Collectors.toMap(
                                QuestStatusSqlRecord::questId,
                                QuestStatusSqlRecord::questStatus
                        ));

                return () -> statusCache.putAll(player, statuses);
            } catch (DataAccessException e) {
                log.error(
                        "Failed to load quest statuses for player {}",
                        player,
                        e);
                throw e;
            }
        });
    }

    @Override
    public void savePlayer(UUID player) {
        try {
            Map<QuestId, QuestStatus> statusMap = statusCache.getAll(player);
            statusDao.savePlayer(player, statusMap);
        } catch (DataAccessException e) {
            log.error(
                    "Failed to save quest status for player {}",
                    player,
                    e
            );
            throw e;
        }
    }

    @Override
    public void saveAll() {
        worker.call(() -> {
            Map<UUID, Map<QuestId, QuestStatus>> statusMap = statusCache.getAllCached();

            if (statusMap.isEmpty()) {
                return null;
            }

            List<Exception> failures = new ArrayList<>();
            statusMap.forEach((player, statuses) -> {
                try {
                    statusDao.savePlayer(player, statuses);
                } catch (Exception ex) {
                    log.error(
                            "Failed to save quest status for player {}",
                            player,
                            ex
                    );
                    failures.add(ex);
                }
            });

            throwIfAnySaveFailed(failures);
            return null;
        });
    }

    @Override
    public void unloadPlayer(UUID player) {
        statusCache.remove(player);
    }

    private void throwIfAnySaveFailed(List<Exception> failures) {
        if (failures.isEmpty()) {
            return;
        }

        IllegalStateException aggregate =
                new IllegalStateException("Failed to save quest statuses for one or more players");
        failures.forEach(aggregate::addSuppressed);
        throw aggregate;
    }
}
