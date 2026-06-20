package de.htwsaar.stl.questplugin.quests.validator;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import org.springframework.stereotype.Repository;

@Repository
public interface QuestValidator {

    boolean validateAll();

    boolean validateQuest(Quest quest);
}
