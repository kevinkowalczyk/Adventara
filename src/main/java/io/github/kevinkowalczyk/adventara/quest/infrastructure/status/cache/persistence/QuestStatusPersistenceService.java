package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.persistence;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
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

/**
 * Service responsible for loading, persisting and unloading player quest
 * statuses.
 *
 * <p>Player quest statuses are kept in an in-memory cache while the player is
 * active. This service provides the persistence lifecycle for those cached
 * statuses: statuses can be loaded asynchronously from persistent storage
 * when a player joins, saved individually or collectively, and removed from
 * the cache when a player leaves.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestStatusPersistenceService implements PlayerDataPart {

    private final QuestStatusCache statusCache;
    private final QuestStatusDao statusDao;

    private final DatabaseWorker worker;

    /**
     * Loads the quest statuses of the given player from persistent storage
     * into the in-memory cache.
     *
     * <p>The loading operation is performed asynchronously using the
     * shared database worker. The returned future completes when the
     * player's quest statuses have been loaded into the cache.</p>
     *
     * @param player the UUID of the player whose quest statuses should be loaded
     * @return a {@link CompletableFuture} that completes when the quest statuses
     *         have been loaded
     */
    public CompletableFuture<Void> loadPlayer(UUID player) {
        return prepareLoad(player).thenAccept(PreparedPlayerDataLoad::apply);
    }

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

                return () -> statusCache.putAll(new PlayerQuestStatuses(player, statuses));
            } catch (DataAccessException e) {
                log.error(
                        "Failed to load quest statuses for player {}",
                        player,
                        e);
                throw e;
            }
        });
    }

    /**
     * Saves the cached quest statuses of the given player to persistent
     * storage.
     *
     * <p>If the player is not currently present in the cache, the behavior
     * depends on the underlying cache implementation.</p>
     *
     * @param player the UUID of the player whose quest statuses should be saved
     */
    @Override
    public void savePlayer(UUID player) {
        try {
            Map<QuestId, QuestStatus> statusMap = statusCache.getAll(player).statuses();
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

    /**
     * Saves the cached quest statuses of all currently cached players to
     * persistent storage.
     *
     * <p>This method is intended to be used for periodic or shutdown
     * persistence of all active players. Every cached player is attempted,
     * even if another player fails. After all attempts, accumulated failures
     * are reported through a single runtime exception.</p>
     */
    public void saveAll() {
        worker.call(() -> {
            List<PlayerQuestStatuses> cached = statusCache.getAllCached();

            if (cached.isEmpty()) {
                return null;
            }

            List<Exception> failures = new ArrayList<>();
            cached.forEach(snapshot -> {
                try {
                    statusDao.savePlayer(snapshot.player(), snapshot.statuses());
                } catch (Exception ex) {
                    log.error(
                            "Failed to save quest status for player {}",
                            snapshot.player(),
                            ex
                    );
                    failures.add(ex);
                }
            });

            throwIfAnySaveFailed(failures);
            return null;
        });
    }

    /**
     * Removes the given player and their quest statuses from the in-memory
     * cache.
     *
     * <p>This method does not persist the player's quest statuses before
     * removing them. The caller is therefore responsible for ensuring that
     * any pending changes have been saved beforehand.</p>
     *
     * @param player the UUID of the player to remove from the cache
     */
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
