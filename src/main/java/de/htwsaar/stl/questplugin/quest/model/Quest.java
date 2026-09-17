package de.htwsaar.stl.questplugin.quest.model;

import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Getter @Setter
public class Quest {

    private String id;
    private String name;
    private String description;
    private QuestType questType;
    private boolean deprecated;

    private List<Objective> objectives;
    private List<Reward> rewards;
    private List<Requirement> requirements;

}