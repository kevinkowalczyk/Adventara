package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.validator.QuestValidationError;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestValidationRule {

    List<QuestValidationError> validate(final Quest quest, final List<Quest> allQuests);

}