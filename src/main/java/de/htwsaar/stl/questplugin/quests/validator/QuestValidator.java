package de.htwsaar.stl.questplugin.quests.validator;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestValidator {

    List<QuestError> validateAll(List<Quest> quests);

}