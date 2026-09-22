package de.htwsaar.stl.questplugin.quest.definition.config;

import de.htwsaar.stl.questplugin.quest.enums.RewardType;
import lombok.Getter;
import lombok.Setter;

/** Raw reward fields read from YAML before validation. */
@Getter @Setter
public class RewardConfig {
    private RewardType name;
    private int amount = 1;
}
