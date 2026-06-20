package de.htwsaar.stl.questplugin.quests.reader;

import lombok.Getter;
import de.htwsaar.stl.questplugin.quests.management.Quest;

import java.util.Map;
import java.util.TreeMap;

@Getter
public class QuestList {

    private final Map<String, Quest> quests = new TreeMap<>();

    public void addQuest(Quest quest) {
        quests.put(quest.getName(), quest);
    }
}