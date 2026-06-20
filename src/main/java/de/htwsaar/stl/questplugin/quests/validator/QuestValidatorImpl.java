package de.htwsaar.stl.questplugin.quests.validator;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;

@Primary
@Component
public class QuestValidatorImpl implements QuestValidator {

    @Override
    public boolean validateAll(List<Quest> quests) {
        return quests
                .stream()
                .allMatch(this::validateQuest);
    }

    @Override
    public boolean validateQuest(Quest quest) {
        if (quest.getName().isEmpty()) {
            return false;
        }
        if (quest.getDescription().isEmpty()) {
            return false;
        }

        if (quest.getQuestType() == null) {
            return false;
        }

        if (quest.getObjectives().isEmpty()) {
            return false;
        }
        if (quest.getRewards().isEmpty()) {
            return false;
        }

//        for (String requiredQuest : quest.getRequiredQuests()) {
//            if (!questList.getQuests().containsKey(requiredQuest)) {
//                return false;
//            }
//        }
        return true;
    }
}
