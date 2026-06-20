package de.htwsaar.stl.questplugin.quests.validator;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.model.QuestList;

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
        System.out.println("Validate Quest: " + quest.getName());
        if (quest.getName().isEmpty()) {
            System.out.println("Return false: name empty");
            return false;
        }
        if (quest.getDescription().isEmpty()) {
            System.out.println("Return false: description empty");
            return false;
        }
        if (quest.getObjectives().isEmpty()) {
            System.out.println("Return false: objectives empty");
            return false;
        }
        if (quest.getRewards().isEmpty()) {
            System.out.println("Return false: rewards empty");
            return false;
        }
        for (String requiredQuest : quest.getRequiredQuests()) {
            if (!questList.getQuests().containsKey(requiredQuest)) {
                return false;
            }
        }
        System.out.println("Return true ");
        return true;
    }
}
