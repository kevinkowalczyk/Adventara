package de.htwsaar.stl.questplugin.database.questStatus;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.service.QuestStatus;

import java.util.Map;
import java.util.UUID;

public interface QuestStatusDao {

    public void addAllQuests(UUID player, Map<String, Quest> quests);

    public QuestStatus getStatus(UUID player, String questName);

    public void clearAllQuests();
}
