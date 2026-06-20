package de.htwsaar.stl.questplugin.quests.validator;

import de.htwsaar.stl.questplugin.quests.model.Quest;

public interface QuestValidator {

    boolean validateAll();

    boolean validateQuest(Quest quest);
}
