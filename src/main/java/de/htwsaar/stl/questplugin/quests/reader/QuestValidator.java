package de.htwsaar.stl.questplugin.quests.reader;

import de.htwsaar.stl.questplugin.quests.management.Quest;

public class QuestValidator {

    private QuestList questList;

    public QuestValidator(QuestList questList) {
        this.questList = questList;
    }

    public boolean validateAll() {
        return questList.getQuests()
                .values()
                .stream()
                .noneMatch(this::validateQuest);
    }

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
            if (questList.getQuests().containsKey(requiredQuest)) {
                return false;
            }
        }
        return true;
    }
}
