package de.htwsaar.stl.questplugin.database.quest.progress;

import de.htwsaar.stl.questplugin.quests.progress.QuestProgressTracker;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface QuestProgressDao {

    //lädt alle Quest-Fortschritte eines Spielers.
    Map<String, QuestProgressTracker> getAllQuestProgress(UUID player);

    //gibt den Fortschritt von einer bestimmten Quest eines Spielers zurück
    Optional<QuestProgressTracker> getQuestProgress(UUID player, String questName);

    //speichert den Fortschritt einer bestimmten Quest für einen bestimmten Spieler
    void saveQuestProgress(UUID player, String questName, QuestProgressTracker tracker);
}
