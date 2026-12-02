package io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.AchievementCache;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.database.AchievementDao;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class AchievementPersistenceService implements PlayerDataPart {
    private final AchievementCache cache;
    private final AchievementDao dao;
    private final Executor executor;

    public AchievementPersistenceService(
            AchievementCache cache,
            AchievementDao dao,
            @Qualifier("playerDataExecutor") Executor executor
    ) {
        this.cache = cache;
        this.dao = dao;
        this.executor = executor;
    }

    @Override
    public void beginLoad(UUID playerId) {
        cache.withPlayer(playerId, state -> {
            state.setReady(false);
            state.setLoadFailed(false);
            return null;
        });
    }

    @Override
    public void loadFailed(UUID playerId) {
        cache.withPlayer(playerId, state -> {
            state.setLoadFailed(true);
            return null;
        });
    }

    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID playerId) {
        return CompletableFuture.supplyAsync(() -> {
            var snapshot = dao.load(playerId);
            return () -> cache.replace(playerId, snapshot);
        }, executor);
    }

    @Override
    public void savePlayer(UUID playerId) {
        dao.save(playerId, cache.snapshot(playerId));
    }

    @Override
    public void unloadPlayer(UUID playerId) {
        // Keep inputs from a failed initial load for a later successful retry.
        cache.withPlayer(playerId, state -> {
            if (state.ready() || state.pending().isEmpty()) {
                cache.remove(playerId);
            }
            return null;
        });
    }
}
