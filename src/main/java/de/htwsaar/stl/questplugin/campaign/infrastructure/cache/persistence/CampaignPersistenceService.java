package de.htwsaar.stl.questplugin.campaign.infrastructure.cache.persistence;

import de.htwsaar.stl.questplugin.playerdata.persistence.PreparedPlayerDataLoad;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Loads, saves and unloads campaign statuses and tracking as part of {@code PlayerData}.
 */
public interface CampaignPersistenceService {

    /** Loads statuses and applies them to the cache once the asynchronous query completes. */
    default CompletableFuture<Void> loadPlayer(UUID player) {
        return prepareLoad(player).thenAccept(PreparedPlayerDataLoad::apply);
    }

    /** Prepares a load whose cache mutation is applied by the player-data coordinator. */
    CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player);

    /** Saves the cached campaign statuses and tracked campaign of one player. */
    void savePlayer(UUID player);

    /** Saves all currently cached campaign data. */
    void saveAll();

    /** Removes a player's campaign statuses and tracking from the cache after unloading. */
    void unloadPlayer(UUID player);
}
