package de.htwsaar.stl.questplugin.status.cache.persistence;

import java.util.UUID;

public interface QuestStatusPersistenceService {

    void loadPlayer(UUID player);

    void savePlayer(UUID player);

    void saveAll();

    void unloadPlayer(UUID player);

}