package de.htwsaar.stl.adventara.quest.infrastructure.definition.config;

import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import lombok.Getter;
import lombok.Setter;

/** Raw reward fields read from YAML before validation. */
@Getter @Setter
public class RewardConfig {
    private RewardType name;
    private int amount = 1;
}
