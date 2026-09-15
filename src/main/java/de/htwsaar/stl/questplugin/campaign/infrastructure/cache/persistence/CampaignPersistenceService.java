package de.htwsaar.stl.questplugin.campaign.infrastructure.cache.persistence;

import de.htwsaar.stl.questplugin.playerdata.persistence.PreparedPlayerDataLoad;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface CampaignPersistenceService {

    default CompletableFuture<Void> loadPlayer(UUID player) {
        return prepareLoad(player).thenAccept(PreparedPlayerDataLoad::apply);
    }

    CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player);

    void savePlayer(UUID player);

    void saveAll();

    void unloadPlayer(UUID player);
}
