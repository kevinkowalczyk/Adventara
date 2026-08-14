package de.htwsaar.stl.questplugin.skills.cache.persistence;

import java.util.UUID;

public interface SkillPersistenceService {

    void loadPlayer(UUID player);

    void savePlayer(UUID player);

    void saveAll();

    void unloadPlayer(UUID player);
}