package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence;

import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;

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
public interface QuestProgressPersistenceService extends PlayerDataPart {

    /**
     * Loads the quest progress of the given player from persistent storage
     * into the in-memory cache.
     *
     * <p>The loading operation is performed asynchronously using the
     * configured database executor. The returned future completes when the
     * player's quest progress has been loaded into the cache.</p>
     *
     * @param player the UUID of the player whose quest progress should be loaded
     * @return a {@link CompletableFuture} that completes when the quest progress
     *         has been loaded
     */
    default CompletableFuture<Void> loadPlayer(UUID player) {
        return prepareLoad(player).thenAccept(PreparedPlayerDataLoad::apply);
    }

    CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player);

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
    void savePlayer(UUID player);

    /**
     * Saves the cached quest progress of all currently cached players to
     * persistent storage.
     *
     * <p>This method is intended to be used for periodic or shutdown
     * persistence of all active players. Every cached player is attempted,
     * even if another player fails. After all attempts, accumulated failures
     * are reported through a single runtime exception.</p>
     */
    void saveAll();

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
    void unloadPlayer(UUID player);

}
