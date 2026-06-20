package de.htwsaar.stl.questplugin.quests.management;

import lombok.Getter;
import lombok.Setter;
import de.htwsaar.stl.questplugin.quests.management.enums.QuestTargetType;

@Getter @Setter
public class Objective {

    private String title;
    private QuestTargetType target;
    private int amount;
}
