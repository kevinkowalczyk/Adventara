package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Service responsible for managing the complete persistence lifecycle of
 * player data.
 *
 * <p>Player data is distributed across multiple persistence services and
 * maintained in their respective in-memory caches while the player is active.
 * This service coordinates loading, saving and removal of all player data
 * across those services.</p>
 *
 * <p>Player data is loaded asynchronously during pre-login, dirty players can
 * be saved collectively, and player data is saved and removed when a player
 * leaves or a pending login is given up.</p>
 */
public interface PlayerDataPersistenceService {

    /**
     * Loads all persistent player data of a login into the corresponding
     * in-memory caches.
     *
     * <p>The data is loaded asynchronously across the individual persistence
     * services. The returned future completes when all player data has been
     * loaded successfully. A superseded or abandoned login completes with a
     * result whose data was not applied.</p>
     *
     * @param session the pending login started by
     *                {@link PlayerLoadCoordinator#beginPendingSession}
     * @return a future containing the load generation and whether its prepared
     *         data was applied
     */
    CompletableFuture<PlayerDataLoadResult> load(PlayerLoadCoordinator.Session session);

    /**
     * Queues the unload of an abandoned login behind its running load.
     *
     * <p>Whatever the load published is removed again. Unsaved data of an
     * earlier login stays cached until a save succeeds.</p>
     *
     * @param session a login that {@link PlayerLoadCoordinator#abandon} took
     *                offline
     */
    CompletableFuture<Void> unloadAbandoned(PlayerLoadCoordinator.Session session);

    /**
     * Queues post-load work behind the player's load and starts it only
     * if that load still belongs to the active session. Preparation may perform
     * database work; publish its results through {@link #applyIfCurrent}.
     */
    CompletableFuture<Void> continueLoad(PlayerDataLoadResult loadResult, Runnable action);

    /**
     * Applies a short in-memory update atomically with the session check.
     * The action must not perform blocking work or access the database.
     *
     * @return whether the update was applied to the active session
     */
    boolean applyIfCurrent(PlayerDataLoadResult loadResult, Runnable action);

    /** Returns whether the load still belongs to the active player session. */
    boolean isCurrent(PlayerDataLoadResult loadResult);

    /**
     * Saves all players that are currently marked as dirty.
     *
     * <p>Only players with pending changes are persisted. Players are marked
     * as clean after their data has been saved successfully. The returned
     * future completes after all scheduled saves have finished.</p>
     */
    CompletableFuture<Void> saveDirtyPlayers();

    /**
     * Saves all cached data of the given player to persistent storage.
     *
     * <p>If the save succeeds, the player is marked as clean. If any part of
     * the save operation fails, the player remains dirty and the method
     * returns {@code false}.</p>
     *
     * @param player the UUID of the player whose data should be saved
     * @return a future containing {@code true} if all player data was saved
     *         successfully, otherwise {@code false}
     */
    CompletableFuture<Boolean> save(UUID player);

    /**
     * Removes all cached data of the given player.
     *
     * <p>This method does not persist the player's data before removing it.
     * The caller is therefore responsible for ensuring that any pending
     * changes have been saved beforehand.</p>
     *
     * @param player the UUID of the player whose data should be removed
     */
    void remove(UUID player);

    /**
     * Saves the player's data if necessary and removes it from all in-memory
     * caches.
     *
     * <p>If the player is not marked as dirty, their cached data is removed
     * immediately. If the player is dirty, their data is saved first and
     * removed only if the save succeeds.</p>
     *
     * @param player the UUID of the player whose data should be saved and
     *               removed
     */
    CompletableFuture<Void> saveAndRemove(UUID player);

}
