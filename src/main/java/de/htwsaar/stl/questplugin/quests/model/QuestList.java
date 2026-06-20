package de.htwsaar.stl.questplugin.quests.model;

import de.htwsaar.stl.questplugin.quests.exception.QuestValidateException;
import lombok.Getter;

import java.util.Map;
import java.util.TreeMap;

@Getter
public class QuestList {

    private final Map<String, Quest> quests = new TreeMap<>();

    public void addQuest(Quest quest) {
        if (quests.containsKey(quest.getName())) {
            throw new QuestValidateException("Quest already exists");
        }
        quests.put(quest.getName(), quest);
    }
}