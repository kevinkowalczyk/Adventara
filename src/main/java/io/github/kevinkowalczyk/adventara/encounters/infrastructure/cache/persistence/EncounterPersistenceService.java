package io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Bridges encounter outcomes to the generation-aware player-data lifecycle. */
public interface EncounterPersistenceService extends PlayerDataPart {
    /**
     * Reads statuses on the encounter database executor without changing the cache.
     * The player-data coordinator applies the result only to the current login generation.
     *
     * @param player the player whose persisted outcomes should be loaded
     * @return the deferred cache update; exceptional when reading fails
     */
    CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player);

    /**
     * Saves an immutable snapshot synchronously on the caller's database execution context.
     * Cache entries and shared dirty tracking remain unchanged on failure.
     *
     * @param player the player whose cached outcomes should be persisted
     * @throws RuntimeException if persistence fails
     */
    void savePlayer(UUID player);

    /**
     * Saves all cached snapshots during shutdown, attempting every player before reporting
     * aggregated failures. Database work runs on the encounter executor; this method waits
     * for completion and must only be called from the shutdown path, not a gameplay task.
     *
     * @throws java.util.concurrent.CompletionException if shutdown persistence fails
     */
    void saveAll();

    /**
     * Removes cached outcomes after the coordinator has checked save success and generation.
     * This method does not save data or clear shared dirty tracking.
     *
     * @param player the player whose cache entries should be removed
     */
    void unloadPlayer(UUID player);
}
