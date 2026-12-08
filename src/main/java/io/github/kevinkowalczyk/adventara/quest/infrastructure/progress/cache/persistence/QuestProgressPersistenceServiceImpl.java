package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence;

import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestProgressPersistenceServiceImpl implements QuestProgressPersistenceService {

    private final QuestProgressDao progressDao;
    private final QuestProgressCache progressCache;

    private final DatabaseWorker worker;

    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        return worker.submit(() -> {
            try {
                Map<String, QuestProgress> progress = progressDao.getActiveQuestProgress(player);
                return () -> progressCache.putAll(player, progress);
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

    @Override
    public void savePlayer(UUID player) {
        try {
            // Deletions first: a quest restarted after its removal is written again below.
            Set<String> removedQuests = progressCache.pendingRemovals(player);
            removedQuests.forEach(questKey -> progressDao.removeProgress(player, questKey));

            Map<String, QuestProgress> progresses = progressCache.getAll(player);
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

    @Override
    public void saveAll() {
        worker.call(() -> {
            Map<UUID, Map<String, QuestProgress>> cached = progressCache.getAllCached();

            if (cached.isEmpty()) {
                return null;
            }

            List<Exception> failures = new ArrayList<>();
            cached.forEach((player, ignored) -> {
                try {
                    savePlayer(player);
                } catch (Exception ex) {
                    log.error(
                            "Failed to save quest progress for player {}",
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
