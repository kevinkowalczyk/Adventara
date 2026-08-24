package de.htwsaar.stl.questplugin.status.cache.persistence;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface QuestStatusPersistenceService {

    CompletableFuture<Void> loadPlayer(UUID player);

    void savePlayer(UUID player);

    void saveAll();

    void unloadPlayer(UUID player);

}