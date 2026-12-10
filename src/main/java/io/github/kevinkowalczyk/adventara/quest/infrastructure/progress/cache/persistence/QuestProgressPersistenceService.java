package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.exception.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Service responsible for loading, persisting and unloading player quest
 * progress.
 *
 * <p>Player quest progress is kept in an in-memory cache while the player is
 * active. This service provides the persistence lifecycle for that cached
 * progress: progress can be loaded asynchronously from persistent storage when
 * a player joins, saved individually or collectively, and removed from the
 * cache when a player leaves.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestProgressPersistenceService implements PlayerDataPart {

    private final QuestProgressDao progressDao;
    private final QuestProgressCache progressCache;

    private final DatabaseWorker worker;

    /**
     * Loads the quest progress of the given player from persistent storage
     * into the in-memory cache.
     *
     * <p>The loading operation is performed asynchronously using the
     * shared database worker. The returned future completes when the
     * player's quest progress has been loaded into the cache.</p>
     *
     * @param player the UUID of the player whose quest progress should be loaded
     * @return a {@link CompletableFuture} that completes when the quest progress
     *         has been loaded
     */
    public CompletableFuture<Void> loadPlayer(UUID player) {
        return prepareLoad(player).thenAccept(PreparedPlayerDataLoad::apply);
    }

    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        return worker.submit(() -> {
            try {
                Map<QuestId, QuestProgress> progress = progressDao.getActiveQuestProgress(player);
                return () -> progressCache.putAll(new PlayerQuestProgress(player, progress));
            } catch (DataAccessException e) {
                log.error(
                        "Failed to load quest progress for player {}",
                        player,
                        e
                );
                throw e;
            }
        });
    }

    /**
     * Saves the cached quest progress of the given player to persistent
     * storage.
     *
     * <p>The current progress is persisted using a snapshot of each quest's
     * progress to ensure that the state written to persistent storage
     * represents a consistent point in time.</p>
     *
     * @param player the UUID of the player whose quest progress should be saved
     */
    @Override
    public void savePlayer(UUID player) {
        try {
            // Deletions first: a quest restarted after its removal is written again below.
            Set<QuestId> removedQuests = progressCache.pendingRemovals(player);
            removedQuests.forEach(questId -> progressDao.removeProgress(player, questId));

            Map<QuestId, QuestProgress> progresses = progressCache.getAll(player).quests();
            progresses.forEach((name, progress) ->
                    progressDao.saveQuestProgress(player, name, progress.snapshot())
            );

            progressCache.clearPendingRemovals(player, removedQuests);
        } catch (DataAccessException e) {
            log.error(
                    "Failed to save quest progress for player {}",
                    player,
                    e
            );
            throw e;
        }
    }

    /**
     * Saves the cached quest progress of all currently cached players to
     * persistent storage.
     *
     * <p>This method is intended to be used for periodic or shutdown
     * persistence of all active players. Every cached player is attempted,
     * even if another player fails. After all attempts, accumulated failures
     * are reported through a single runtime exception.</p>
     */
    public void saveAll() {
        worker.call(() -> {
            List<PlayerQuestProgress> cached = progressCache.getAllCached();

            if (cached.isEmpty()) {
                return null;
            }

            List<Exception> failures = new ArrayList<>();
            cached.forEach(snapshot -> {
                try {
                    savePlayer(snapshot.player());
                } catch (Exception ex) {
                    log.error(
                            "Failed to save quest progress for player {}",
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
     * Removes the given player and their quest progress from the in-memory
     * cache.
     *
     * <p>This method does not persist the player's quest progress before
     * removing it. The caller is therefore responsible for ensuring that any
     * pending changes have been saved beforehand.</p>
     *
     * @param player the UUID of the player to remove from the cache
     */
    @Override
    public void unloadPlayer(UUID player) {
        progressCache.remove(player);
    }

    private void throwIfAnySaveFailed(List<Exception> failures) {
        if (failures.isEmpty()) {
            return;
        }

        IllegalStateException aggregate =
                new IllegalStateException("Failed to save quest progress for one or more players");
        failures.forEach(aggregate::addSuppressed);
        throw aggregate;
    }
}
