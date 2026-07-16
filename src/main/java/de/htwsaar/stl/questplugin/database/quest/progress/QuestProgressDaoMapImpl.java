package de.htwsaar.stl.questplugin.database.quest.progress;

import de.htwsaar.stl.questplugin.quests.progress.QuestProgressTracker;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public class QuestProgressDaoMapImpl implements QuestProgressDao {

    private final Map<UUID, Map<String, QuestProgressTracker>> questProgressMap = new HashMap<>();

    @Override
    public Map<String, QuestProgressTracker> getAllQuestProgress(UUID player) {
         Map<String, QuestProgressTracker> allQuestProgressOfPlayer =  questProgressMap.get(player);

        if (allQuestProgressOfPlayer == null) {
            return Collections.emptyMap();
        }
        return Map.copyOf(allQuestProgressOfPlayer);
    }

    @Override
    public Optional<QuestProgressTracker> getQuestProgress(UUID player, String questName) {

        // zuerst wird geprüft ob es den spieler überhaupt gibt
        Map<String, QuestProgressTracker> questProgressOfPlayer =  questProgressMap.get(player);

        // falls nein wird ein leeres optional zurückgegeben
        if (questProgressOfPlayer == null) {
            return Optional.empty();
        }

        //falls ja, wird die bestimmte Quest gesucht
        QuestProgressTracker questProgressTracker = questProgressOfPlayer.get(questName);

        return Optional.ofNullable(questProgressTracker);
    }

    @Override
    public void saveQuestProgress(UUID player, String questName , QuestProgressTracker progressTracker) {

        //als erstes prüfen wir ob Spieler schon eine eigene map für seinen questfortschritt hat
        Map<String, QuestProgressTracker> progressMap =  questProgressMap.get(player);

        //falls der Spieler noch keine Map besitzt, erstellen wir eine neue Hashmap
        if (progressMap == null) {

            progressMap = new HashMap<>();
            questProgressMap.put(player, progressMap);
            //Die neue innere Map wird dem Spieler zugeordnet
        }
        // die neue hashmap bekommt den fortschrittszähler
        progressMap.put(questName, progressTracker);
    }
}
