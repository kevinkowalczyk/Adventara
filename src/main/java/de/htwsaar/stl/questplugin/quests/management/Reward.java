package de.htwsaar.stl.questplugin.quests.management;

import de.htwsaar.stl.questplugin.quests.management.enums.RewardType;
import lombok.Getter;
import lombok.Setter;


@Getter @Setter
public class Reward {
    private RewardType name;
    private int amount;

}
