package de.htwsaar.stl.adventara.achievement.infrastructure.cache.persistence;

import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCache;
import de.htwsaar.stl.adventara.achievement.infrastructure.database.AchievementDao;
import de.htwsaar.stl.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Service
public class AchievementPersistenceService {
    private final AchievementCache cache;
    private final AchievementDao dao;
    private final Executor executor;

    public AchievementPersistenceService(AchievementCache cache, AchievementDao dao,
                                         @Qualifier("playerDataExecutor") Executor executor) {
        this.cache = cache;
        this.dao = dao;
        this.executor = executor;
    }

    public void beginLoad(UUID player) {
        cache.withPlayer(player, state -> { state.setReady(false); state.setLoadFailed(false); return null; });
    }

    public void loadFailed(UUID player) {
        cache.withPlayer(player, state -> { state.setLoadFailed(true); return null; });
    }

    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        return CompletableFuture.supplyAsync(() -> {
            var snapshot = dao.load(player);
            return () -> cache.replace(player, snapshot);
        }, executor);
    }

    public void savePlayer(UUID player) { dao.save(player, cache.snapshot(player)); }
    public void unloadPlayer(UUID player) {
        // Keep inputs from a failed initial load for a later successful retry.
        cache.withPlayer(player, state -> {
            if (state.ready() || state.pending().isEmpty()) cache.remove(player);
            return null;
        });
    }
}
