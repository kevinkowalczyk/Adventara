package de.htwsaar.stl.questplugin.progress.cache.persistence;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface QuestProgressPersistenceService {

    CompletableFuture<Void> loadPlayer(UUID player);

    void savePlayer(UUID player);

    void saveAll();

    void unloadPlayer(UUID player);

}