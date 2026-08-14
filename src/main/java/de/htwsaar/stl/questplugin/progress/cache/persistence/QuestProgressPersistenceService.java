package de.htwsaar.stl.questplugin.progress.cache.persistence;

import java.util.UUID;

public interface QuestProgressPersistenceService {

    void loadPlayer(UUID player);

    void savePlayer(UUID player);

    void saveAll();

    void unloadPlayer(UUID player);

}