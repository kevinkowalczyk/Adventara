package io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Loads, saves and unloads discovered structures as one part of a player's
 * coordinated persistent data.
 */
public interface PlayerDiscoveryPersistenceService extends PlayerDataPart {

    /** Loads and immediately applies a player's persisted discoveries. */
    default CompletableFuture<Void> loadPlayer(UUID player) {
        return prepareLoad(player).thenAccept(PreparedPlayerDataLoad::apply);
    }

    /**
     * Reads discoveries asynchronously and returns a deferred cache mutation,
     * allowing the player-data coordinator to reject stale login loads.
     */
    CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player);

    /** Persists an immutable snapshot of one player's cached discoveries. */
    void savePlayer(UUID player);

    /** Saves every player currently present in the discovery cache. */
    void saveAll();

    /** Removes one player's discovery data from memory without deleting it. */
    void unloadPlayer(UUID player);

}
