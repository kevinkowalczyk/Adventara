package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.shared.application.async.Futures;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Loads, saves and unloads all {@link PlayerDataPart}s of a player as one unit. Every operation
 * runs in the player's {@link PlayerLoadCoordinator} queue; the sequence is in
 * {@code docs/architecture/playerdata/lifecycle.md}.
 *
 * <p>The order of the parts does not matter: a failed save keeps the player dirty, so the next
 * attempt writes all of them again.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlayerDataPersistenceService {

    private final PlayerLoadCoordinator loadCoordinator;
    private final List<PlayerDataPart> parts;
    private final EncounterSessionTermination encounters;
    private final PlayerDataCache playerDataCache;
    private final DatabaseWorker worker;

    // ---------------------------------------------------------------- load

    /**
     * Loads a pending login's data into the caches, then runs {@code reconcile} behind it in the
     * player's queue while the login is still current.
     *
     * <p>Reconcile is passed in because persistence must not depend on the quest, campaign and
     * achievement ports; the loader supplies that work. A failing reconcile fails the future but
     * does not mark the login failed.</p>
     *
     * @param session the pending login started by {@link PlayerLoadCoordinator#beginPendingSession}
     * @param reconcile work to run after the data was published, on the database worker
     * @return {@code true} if the data was published and the login is still current after
     *         reconcile; {@code false} if a newer login or an abandon won meanwhile
     */
    public CompletableFuture<Boolean> load(PlayerLoadCoordinator.Session session, Runnable reconcile) {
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
                .whenComplete((applied, failure) -> {
                    if (failure != null) {
                        loadCoordinator.markFailed(session);
                        loadCoordinator.applyIfCurrent(
                                session, () -> parts.forEach(part -> part.loadFailed(player)));
                    }
                })
                .thenCompose(applied -> applied
                        ? reconcileQueued(session, reconcile)
                        : CompletableFuture.completedFuture(false));
    }

    /**
     * A rejoin while unsaved data of the previous login is still cached: the cache is newer than
     * the database, so the new login takes it over instead of loading.
     */
    private CompletableFuture<Boolean> adoptRetainedData(PlayerLoadCoordinator.Session session) {
        return CompletableFuture.completedFuture(loadCoordinator.applyLoadedData(session, () -> { }));
    }

    /**
     * Submits every part's read to the database worker, where they run one after another, and publishes all
     * of them at once if the login is still current.
     */
    private CompletableFuture<Boolean> readAndPublish(PlayerLoadCoordinator.Session session) {
        List<CompletableFuture<PreparedPlayerDataLoad>> reads = parts.stream()
                .map(part -> part.prepareLoad(session.player()))
                .toList();
        return Futures.allOf(reads)
                .thenApply(ignored -> loadCoordinator.applyLoadedData(
                        session, () -> reads.forEach(read -> read.join().apply())));
    }

    /**
     * Runs the reconcile as its own queued operation, after the data was published. It is skipped
     * if the login lost the race meanwhile; the result tells whether the login is still current.
     */
    private CompletableFuture<Boolean> reconcileQueued(PlayerLoadCoordinator.Session session, Runnable reconcile) {
        UUID player = session.player();
        return loadCoordinator.enqueue(player, () -> worker.submit(() -> {
            if (loadCoordinator.isStillCurrent(player, session.generation())) {
                reconcile.run();
            }
            return loadCoordinator.isStillCurrent(player, session.generation());
        }));
    }

    /**
     * Queues the unload of an abandoned login behind its running load. Unsaved
     * data of an earlier login stays cached until a save succeeds.
     *
     * @param session a login that {@link PlayerLoadCoordinator#abandon} took offline
     */
    public CompletableFuture<Void> unloadAbandoned(PlayerLoadCoordinator.Session session) {
        UUID player = session.player();
        // Dirty data here belongs to an earlier logout whose save failed; its retry unloads it.
        return loadCoordinator.enqueue(player, () -> worker.execute(() -> unloadIfOfflineAndClean(session)));
    }

    // ---------------------------------------------------------------- save

    /** Saves all dirty players; completes after all scheduled saves have finished. */
    public CompletableFuture<Void> saveDirtyPlayers() {
        List<CompletableFuture<Boolean>> saves = playerDataCache.getDirtyPlayers()
                .stream()
                .map(this::save)
                .toList();
        return Futures.allOf(saves);
    }

    /**
     * Saves all cached data of the player.
     *
     * @param player the player whose data should be saved
     * @return {@code true} if every part was saved; {@code false} keeps the player dirty
     */
    public CompletableFuture<Boolean> save(UUID player) {
        return loadCoordinator.enqueue(player, () ->
                worker.submit(() -> {
                    boolean saved = saveNow(player);
                    if (saved) {
                        // A logout whose earlier save failed is finished by this retry.
                        unloadIfOfflineAndClean(player);
                    }
                    return saved;
                })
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

    /**
     * Removes all cached data of the player without saving it first.
     *
     * @param player the player whose data should be removed
     */
    private void remove(UUID player) {
        parts.forEach(part -> part.unloadPlayer(player));
        playerDataCache.remove(player);
    }

    /**
     * Saves the player's data if it is dirty, then removes it from the caches. Data stays cached if
     * the save fails.
     *
     * @param player the player whose data should be saved and removed
     */
    public CompletableFuture<Void> saveAndRemove(UUID player) {
        CompletableFuture<Void> encounterOutcomesApplied = new CompletableFuture<>();
        // A rejoin either happened before this logout or queues its load behind the save.
        PlayerLoadCoordinator.EndedSession<Void> logout = loadCoordinator.endSessionAndEnqueue(player,
                session -> encounterOutcomesApplied.thenCompose(ignored ->
                        worker.execute(() -> saveAndUnload(session))));
        stopEncounters(logout.session(), encounterOutcomesApplied);
        return logout.completion();
    }

    /** Lets running encounters record their results before the final save captures the data. */
    private void stopEncounters(PlayerLoadCoordinator.Session session, CompletableFuture<Void> outcomesApplied) {
        Futures.call(() -> encounters.stopForPlayer(session.player(), session.generation())
                        .toCompletableFuture())
                .whenComplete((ignored, failure) -> {
                    if (failure == null) {
                        outcomesApplied.complete(null);
                    } else {
                        outcomesApplied.completeExceptionally(failure);
                    }
                });
    }

    /** Saves the finished login after result processing and removes only clean offline data. */
    private void saveAndUnload(PlayerLoadCoordinator.Session session) {
        UUID player = session.player();
        if (playerDataCache.isDirty(player) && !saveNow(player)) {
            throw new CompletionException(
                    new IllegalStateException("Could not save player data for " + player));
        }
        unloadIfOfflineAndClean(session);
    }

    /** Removes the login's data if it is still offline and has no unsaved changes; a rejoin prevents it. */
    private void unloadIfOfflineAndClean(PlayerLoadCoordinator.Session session) {
        UUID player = session.player();
        loadCoordinator.applyIfInactive(session,
                () -> !playerDataCache.isDirty(player), () -> remove(player));
    }

    /** Like the session variant, for whichever login is cached for the player; used by save retries. */
    private void unloadIfOfflineAndClean(UUID player) {
        loadCoordinator.applyIfInactive(player,
                () -> !playerDataCache.isDirty(player), () -> remove(player));
    }
}
