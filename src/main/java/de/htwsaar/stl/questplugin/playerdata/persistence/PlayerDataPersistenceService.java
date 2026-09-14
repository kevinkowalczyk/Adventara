package de.htwsaar.stl.questplugin.playerdata.persistence;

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
 * <p>Player data can be loaded asynchronously when a player joins, dirty
 * players can be saved collectively, and player data can be saved and removed
 * when a player leaves.</p>
 */
public interface PlayerDataPersistenceService {

    /**
     * Loads all persistent player data into the corresponding in-memory
     * caches.
     *
     * <p>The data is loaded asynchronously across the individual persistence
     * services. The returned future completes when all player data has been
     * loaded successfully.</p>
     *
     * @param player the UUID of the player whose data should be loaded
     * @return a {@link CompletableFuture} that completes when all player data
     *         has been loaded
     */
    CompletableFuture<Void> load(UUID player);

    /**
     * Saves all players that are currently marked as dirty.
     *
     * <p>Only players with pending changes are persisted. Players are marked
     * as clean after their data has been saved successfully.</p>
     */
    void saveDirtyPlayers();

    /**
     * Saves all cached data of the given player to persistent storage.
     *
     * <p>If the save succeeds, the player is marked as clean. If any part of
     * the save operation fails, the player remains dirty and the method
     * returns {@code false}.</p>
     *
     * @param player the UUID of the player whose data should be saved
     * @return {@code true} if all player data was saved successfully;
     *         {@code false} otherwise
     */
    boolean save(UUID player);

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
    void saveAndRemove(UUID player);

}
