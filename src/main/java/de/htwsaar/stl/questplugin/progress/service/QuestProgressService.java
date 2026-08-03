package de.htwsaar.stl.questplugin.progress.service;

import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;

import java.util.Map;
import java.util.UUID;

public interface QuestProgressService {

    void createProgress(UUID player, String questName);

    QuestProgress getTracker(UUID player, String questName);

    Map<String, Integer> getProgress(UUID player, String questName);

    Map<String, QuestProgress> getQuestProgress(UUID player);

    void handleProgress(final UUID player, final QuestTargetType target);

    void saveAll();

    void removePlayerAndSave(UUID player);

    void loadPlayer(UUID player);

}