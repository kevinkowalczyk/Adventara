package de.htwsaar.stl.questplugin.quest.model;

import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class Objective {

    private String key;
    private String title;
    private QuestTargetType target;
    private int amount = 1;
}
