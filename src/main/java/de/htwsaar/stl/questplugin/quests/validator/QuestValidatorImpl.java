package de.htwsaar.stl.questplugin.quests.validator;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.model.QuestList;
import org.springframework.context.annotation.Primary;

@Primary
public class QuestValidatorImpl implements QuestValidator {

    private QuestList questList;

    public QuestValidatorImpl(QuestList questList) {
        this.questList = questList;
    }

    @Override
    public boolean validateAll() {
        return questList.getQuests()
                .values()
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
        if (quest.getObjectives().isEmpty()) {
            return false;
        }
        if (quest.getRewards().isEmpty()) {
            return false;
        }
        for (String requiredQuest : quest.getRequiredQuests()) {
            if (!questList.getQuests().containsKey(requiredQuest)) {
                return false;
            }
        }
        return true;
    }
}
