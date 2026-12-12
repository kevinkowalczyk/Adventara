package io.github.kevinkowalczyk.adventara.quest.infrastructure.log.persistence;

import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLogSnapshot;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.log.cache.QuestLogCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.QuestStatusDao;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.exception.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Loads, saves and unloads the quest log of each player: statuses and objective progress.
 *
 * <p>The log lives in the in-memory cache while the player is active. Loading restores statuses and
 * the progress of active quests together. Saving takes one snapshot of the log, writes the statuses,
 * deletes stored progress of quests that are no longer active and writes the progress of the active
 * quests.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestLogPersistenceService implements PlayerDataPart {

    private final QuestLogCache logCache;
    private final QuestStatusDao statusDao;
    private final QuestProgressDao progressDao;
    private final DatabaseTransactions transactions;

    private final DatabaseWorker worker;

    /**
     * Loads the quest log of the given player into the in-memory cache.
     *
     * @param player the UUID of the player whose quest log should be loaded
     * @return a future that completes when the log has been loaded into the cache
     */
    public CompletableFuture<Void> loadPlayer(UUID player) {
        return prepareLoad(player).thenAccept(PreparedPlayerDataLoad::apply);
    }

    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        return worker.submit(() -> {
            try {
                PlayerQuestStatuses statuses = statusDao.getPlayerStatuses(player);
                PlayerQuestProgress progress = progressDao.getActiveQuestProgress(player);
                QuestLog restored = QuestLog.restore(statuses, progress);
                return () -> logCache.put(restored);
            } catch (DataAccessException e) {
                log.error("Failed to load quest log for player {}", player, e);
                throw e;
            }
        });
    }

    /**
     * Saves the cached quest log of the given player. A player without a cached log is not touched.
     *
     * @param player the UUID of the player whose quest log should be saved
     */
    @Override
    public void savePlayer(UUID player) {
        logCache.snapshotOf(player).ifPresent(this::save);
    }

    /**
     * Saves the cached quest logs of all currently cached players. Every cached player is attempted,
     * even if another player fails. After all attempts, accumulated failures are reported through a
     * single runtime exception.
     */
    public void saveAll() {
        worker.call(() -> {
            List<QuestLogSnapshot> cached = logCache.getAllCached();

            if (cached.isEmpty()) {
                return null;
            }

            List<Exception> failures = new ArrayList<>();
            cached.forEach(snapshot -> {
                try {
                    save(snapshot);
                } catch (Exception ex) {
                    log.error(
                            "Failed to save quest log for player {}",
                            snapshot.statuses().player(),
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
     * Removes the given player and their quest log from the in-memory cache.
     *
     * <p>This method does not persist the log before removing it. The caller is therefore responsible
     * for ensuring that any pending changes have been saved beforehand.</p>
     *
     * @param player the UUID of the player to remove from the cache
     */
    @Override
    public void unloadPlayer(UUID player) {
        logCache.remove(player);
    }

    /**
     * Writes one snapshot in one transaction, so either all of it is stored or none of it. Deletions come before the
     * writes of progress, so a quest that is active again is written with its new progress.
     */
    private void save(QuestLogSnapshot snapshot) {
        UUID player = snapshot.statuses().player();
        try {
            transactions.inTransaction(() -> {
                statusDao.savePlayer(snapshot.statuses());
                progressDao.removeProgressExcept(player, activeQuests(snapshot.statuses()));
                snapshot.progress().quests().forEach((questId, progress) ->
                        progressDao.saveQuestProgress(player, questId, progress.snapshot())
                );
            });
        } catch (DataAccessException e) {
            log.error("Failed to save quest log for player {}", player, e);
            throw e;
        }
    }

    private static Set<QuestId> activeQuests(PlayerQuestStatuses statuses) {
        return statuses.statuses().entrySet().stream()
                .filter(entry -> entry.getValue() == QuestStatus.ACTIVE)
                .map(entry -> entry.getKey())
                .collect(Collectors.toUnmodifiableSet());
    }

    private void throwIfAnySaveFailed(List<Exception> failures) {
        if (failures.isEmpty()) {
            return;
        }

        IllegalStateException aggregate =
                new IllegalStateException("Failed to save quest logs for one or more players");
        failures.forEach(aggregate::addSuppressed);
        throw aggregate;
    }
}
