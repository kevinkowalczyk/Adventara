package de.htwsaar.stl.questplugin.quests.model;

import de.htwsaar.stl.questplugin.quests.model.enums.RewardType;
import lombok.Getter;
import lombok.Setter;


@Getter @Setter
public class Reward {
    private RewardType name;
    private int amount = 1;

}
