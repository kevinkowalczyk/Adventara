package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * Loads, saves and unloads all {@link PlayerDataPart}s of a player as one unit.
 *
 * <p>Every operation runs in the player's queue of the {@link PlayerLoadCoordinator}, so a save,
 * a logout and a rejoin for the same player never overlap. Login generations decide whether a
 * result may still touch the caches:</p>
 * <ul>
 *   <li><b>Load:</b> read all parts from the database, then publish them only if the login that
 *       requested them is still current. A rejoin before the previous logout finished unloading
 *       adopts the cached data instead of reading stale rows.</li>
 *   <li><b>Save:</b> write a snapshot of every part and mark the player clean only for the dirty
 *       version captured before writing; changes made meanwhile stay dirty.</li>
 *   <li><b>Logout:</b> end the session, wait until running encounters have applied their results,
 *       then save and unload. Data stays cached if saving fails or the player rejoined.</li>
 *   <li><b>Abandoned login:</b> queued behind the login's own load, so whatever it published is
 *       removed again. Nothing is saved: a pending login has not changed anything yet.</li>
 * </ul>
 *
 * <p>The order of the parts is irrelevant: a failed save keeps the player dirty, so every part
 * is written again on the next attempt.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlayerDataPersistenceServiceImpl implements PlayerDataPersistenceService {

    private final PlayerLoadCoordinator loadCoordinator;
    private final List<PlayerDataPart> parts;
    private final EncounterSessionTermination encounters;
    private final PlayerDataCache playerDataCache;
    @Qualifier("playerDataExecutor")
    private final Executor dbExecutor;

    // ---------------------------------------------------------------- load

    @Override
    public CompletableFuture<PlayerDataLoadResult> load(PlayerLoadCoordinator.Session session) {
        UUID player = session.player();
        try {
            loadCoordinator.applyIfCurrent(session, () -> parts.forEach(part -> part.beginLoad(player)));
        } catch (RuntimeException failure) {
            loadCoordinator.markFailed(session);
            return CompletableFuture.failedFuture(failure);
        }
        return loadCoordinator.enqueue(player, () -> playerDataCache.isDirty(player)
                        ? adoptRetainedData(session)
                        : readAndPublish(session))
                .whenComplete((result, failure) -> {
                    if (failure != null) {
                        loadCoordinator.markFailed(session);
                        loadCoordinator.applyIfCurrent(
                                session, () -> parts.forEach(part -> part.loadFailed(player)));
                    }
                });
    }

    /**
     * A rejoin while unsaved data of the previous login is still cached: the cache is newer than
     * the database, so the new login takes it over instead of loading.
     */
    private CompletableFuture<PlayerDataLoadResult> adoptRetainedData(PlayerLoadCoordinator.Session session) {
        boolean adopted = loadCoordinator.applyLoadedData(session, () -> { });
        return CompletableFuture.completedFuture(
                new PlayerDataLoadResult(session.player(), session.generation(), adopted));
    }

    /** Reads every part in parallel and publishes all of them at once if the login is still current. */
    private CompletableFuture<PlayerDataLoadResult> readAndPublish(PlayerLoadCoordinator.Session session) {
        UUID player = session.player();
        List<CompletableFuture<PreparedPlayerDataLoad>> reads = parts.stream()
                .map(part -> part.prepareLoad(player))
                .toList();
        return CompletableFuture.allOf(reads.toArray(CompletableFuture[]::new))
                .thenApply(ignored -> {
                    boolean applied = loadCoordinator.applyLoadedData(
                            session, () -> reads.forEach(read -> read.join().apply()));
                    return new PlayerDataLoadResult(player, session.generation(), applied);
                });
    }

    @Override
    public CompletableFuture<Void> continueLoad(PlayerDataLoadResult loadResult, Runnable action) {
        return loadCoordinator.enqueue(loadResult.player(), () ->
                CompletableFuture.runAsync(() -> {
                    if (isCurrent(loadResult)) {
                        action.run();
                    }
                }, dbExecutor)
        );
    }

    @Override
    public boolean applyIfCurrent(PlayerDataLoadResult loadResult, Runnable action) {
        return loadResult.applied() && loadCoordinator.applyIfCurrent(
                new PlayerLoadCoordinator.Session(loadResult.player(), loadResult.generation()), action);
    }

    @Override
    public boolean isCurrent(PlayerDataLoadResult loadResult) {
        return loadResult.applied()
                && loadCoordinator.isStillCurrent(loadResult.player(), loadResult.generation());
    }

    @Override
    public CompletableFuture<Void> unloadAbandoned(PlayerLoadCoordinator.Session session) {
        UUID player = session.player();
        // Dirty data here belongs to an earlier logout whose save failed; its retry unloads it.
        return loadCoordinator.enqueue(player, () -> CompletableFuture.runAsync(() ->
                loadCoordinator.applyIfInactive(session,
                        () -> !playerDataCache.isDirty(player), () -> remove(player)),
                dbExecutor));
    }

    // ---------------------------------------------------------------- save

    @Override
    public CompletableFuture<Void> saveDirtyPlayers() {
        List<CompletableFuture<Boolean>> saves = playerDataCache.getDirtyPlayers()
                .stream()
                .map(this::save)
                .toList();
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    @Override
    public CompletableFuture<Boolean> save(UUID player) {
        return loadCoordinator.enqueue(player, () ->
                CompletableFuture.supplyAsync(() -> {
                    boolean saved = saveNow(player);
                    if (saved) {
                        // A logout whose earlier save failed is finished by this retry.
                        unloadIfOfflineAndClean(player);
                    }
                    return saved;
                }, dbExecutor)
        );
    }

    /** Persists a versioned snapshot; newer changes keep the player dirty for another save. */
    private boolean saveNow(UUID player) {
        long dirtyVersion = playerDataCache.getDirtyVersion(player);
        try {
            parts.forEach(part -> part.savePlayer(player));
            playerDataCache.markClean(player, dirtyVersion);
            return true;
        } catch (Exception ex) {
            log.error("Could not save player data for {}", player, ex);
            return false;
        }
    }

    // ---------------------------------------------------------------- unload

    @Override
    public void remove(UUID player) {
        parts.forEach(part -> part.unloadPlayer(player));
        playerDataCache.remove(player);
    }

    @Override
    public CompletableFuture<Void> saveAndRemove(UUID player) {
        CompletableFuture<Void> encounterOutcomesApplied = new CompletableFuture<>();
        // A rejoin either happened before this logout or queues its load behind the save.
        PlayerLoadCoordinator.EndedSession<Void> logout = loadCoordinator.endSessionAndEnqueue(player,
                session -> encounterOutcomesApplied.thenCompose(ignored ->
                        CompletableFuture.runAsync(() -> saveAndUnload(session), dbExecutor)));
        stopEncounters(logout.session(), encounterOutcomesApplied);
        return logout.completion();
    }

    /** Lets running encounters record their results before the final save captures the data. */
    private void stopEncounters(PlayerLoadCoordinator.Session session, CompletableFuture<Void> outcomesApplied) {
        try {
            encounters.stopForPlayer(session.player(), session.generation())
                    .whenComplete((ignored, failure) -> {
                        if (failure == null) {
                            outcomesApplied.complete(null);
                        } else {
                            outcomesApplied.completeExceptionally(failure);
                        }
                    });
        } catch (RuntimeException failure) {
            outcomesApplied.completeExceptionally(failure);
        }
    }

    /** Saves the finished login after result processing and removes only clean offline data. */
    private void saveAndUnload(PlayerLoadCoordinator.Session session) {
        UUID player = session.player();
        if (playerDataCache.isDirty(player) && !saveNow(player)) {
            throw new CompletionException(
                    new IllegalStateException("Could not save player data for " + player));
        }
        loadCoordinator.applyIfInactive(session,
                () -> !playerDataCache.isDirty(player), () -> remove(player));
    }

    private void unloadIfOfflineAndClean(UUID player) {
        loadCoordinator.applyIfInactive(player,
                () -> !playerDataCache.isDirty(player), () -> remove(player));
    }
}
