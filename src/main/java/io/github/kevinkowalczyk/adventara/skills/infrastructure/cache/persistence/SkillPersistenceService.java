package io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Service responsible for loading, persisting and unloading player skills.
 *
 * <p>Player skills are kept in an in-memory cache while the player is active.
 * This service provides the persistence lifecycle for those cached skills:
 * skills can be loaded from persistent storage when a player joins, saved
 * individually or collectively, and removed from the cache when a player
 * leaves.</p>
 */
public interface SkillPersistenceService extends PlayerDataPart {

    /**
     * Loads the skills of the given player from persistent storage into the
     * in-memory cache.
     *
     * @param player the UUID of the player whose skills should be loaded
     * @return a {@link CompletableFuture} that completes when the skills
     *        have been loaded
     */
    default CompletableFuture<Void> loadPlayer(UUID player) {
        return prepareLoad(player).thenAccept(PreparedPlayerDataLoad::apply);
    }

    CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player);

    /**
     * Saves the cached skills of the given player to persistent storage.
     *
     * <p>If the player is not currently present in the cache, nothing is
     * persisted.</p>
     *
     * @param player the UUID of the player whose skills should be saved
     */
    void savePlayer(UUID player);

    /**
     * Saves the cached skills of all currently cached players to persistent
     * storage.
     *
     * <p>This method is intended to be used for periodic or shutdown
     * persistence of all active players. Every cached player is attempted,
     * even if another player fails. After all attempts, accumulated failures
     * are reported through a single runtime exception.</p>
     */
    void saveAll();

    /**
     * Removes the given player and their skills from the in-memory cache.
     *
     * <p>This method does not persist the player's skills before removing
     * them. The caller is therefore responsible for ensuring that any
     * pending changes have been saved beforehand.</p>
     *
     * @param player the UUID of the player to remove from the cache
     */
    void unloadPlayer(UUID player);
}
