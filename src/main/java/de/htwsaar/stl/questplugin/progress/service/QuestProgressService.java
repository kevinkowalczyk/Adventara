package de.htwsaar.stl.questplugin.progress.service;

import de.htwsaar.stl.questplugin.progress.model.QuestProgressTracker;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;

import java.util.Map;
import java.util.UUID;

public interface QuestProgressService {

    void createProgress(UUID player, String questName);

    QuestProgressTracker getTracker(UUID player, String questName);

    Map<String, Integer> getProgress(UUID player, String questName);

    void handleProgress(final UUID player, final QuestTargetType target);

    Map<String, QuestProgressTracker> getQuestProgress(UUID player);
}