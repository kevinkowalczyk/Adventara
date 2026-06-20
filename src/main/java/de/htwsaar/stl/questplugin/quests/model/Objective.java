package de.htwsaar.stl.questplugin.quests.model;

import de.htwsaar.stl.questplugin.quests.model.enums.QuestTargetType;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class Objective {

    private String title = "";
    private QuestTargetType target;
    private int amount = 1;
}
