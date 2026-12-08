package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Loads, saves and removes the data of all {@link PlayerDataPart}s of a player.
 * The login sequence is described in {@code docs/architecture/playerdata/lifecycle.md}.
 */
public interface PlayerDataPersistenceService {

    /**
     * Loads the data of a pending login into the caches.
     *
     * @param session the pending login started by
     *                {@link PlayerLoadCoordinator#beginPendingSession}
     * @return the load result; its data is not applied if the login was superseded or abandoned
     */
    CompletableFuture<PlayerDataLoadResult> load(PlayerLoadCoordinator.Session session);

    /**
     * Queues the unload of an abandoned login behind its running load. Unsaved
     * data of an earlier login stays cached until a save succeeds.
     *
     * @param session a login that {@link PlayerLoadCoordinator#abandon} took offline
     */
    CompletableFuture<Void> unloadAbandoned(PlayerLoadCoordinator.Session session);

    /**
     * Queues post-load work behind the player's load. The preparation may use the
     * database; publish its results through {@link #applyIfCurrent}.
     */
    CompletableFuture<Void> continueLoad(PlayerDataLoadResult loadResult, Runnable action);

    /**
     * Applies a short in-memory update if the load still belongs to the active
     * session. The action must not block or use the database.
     *
     * @return whether the update was applied
     */
    boolean applyIfCurrent(PlayerDataLoadResult loadResult, Runnable action);

    /** Returns whether the load still belongs to the active player session. */
    boolean isCurrent(PlayerDataLoadResult loadResult);

    /** Saves all dirty players; completes after all scheduled saves have finished. */
    CompletableFuture<Void> saveDirtyPlayers();

    /**
     * Saves all cached data of the player.
     *
     * @param player the player whose data should be saved
     * @return {@code true} if every part was saved; {@code false} keeps the player dirty
     */
    CompletableFuture<Boolean> save(UUID player);

    /**
     * Removes all cached data of the player without saving it first.
     *
     * @param player the player whose data should be removed
     */
    void remove(UUID player);

    /**
     * Saves the player's data if it is dirty, then removes it from the caches. Data stays cached if
     * the save fails.
     *
     * @param player the player whose data should be saved and removed
     */
    CompletableFuture<Void> saveAndRemove(UUID player);

}
