package de.htwsaar.stl.questplugin.service.progress;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.progress.QuestProgressTracker;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class QuestProgressService {

    @Getter
    private final Map<String, QuestProgressTracker>  questProgressMap = new HashMap<>();

    public void acceptQuest(UUID player, Quest quest) {
        String key = player + ":" + quest.getName();
        QuestProgressTracker tracker = new QuestProgressTracker(quest.getObjectives());
        questProgressMap.put(key,tracker);
    }

    public QuestProgressTracker getTracker(UUID player, String questName) {
        return questProgressMap.get(player + ":" + questName);
    }
}
