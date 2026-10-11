package de.htwsaar.stl.adventara.quest.infrastructure.progress.cache;

import de.htwsaar.stl.adventara.quest.application.port.QuestProgressStore;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;

import java.util.Map;
import java.util.UUID;

/** Gameplay progress store plus the bulk operations used by load, save and unload. */
public interface QuestProgressCache extends QuestProgressStore {

    void putAll(UUID player, Map<String, QuestProgress> progressByQuest);

    Map<String, QuestProgress> remove(UUID player);

    Map<UUID, Map<String, QuestProgress>> getAllCached();

}
