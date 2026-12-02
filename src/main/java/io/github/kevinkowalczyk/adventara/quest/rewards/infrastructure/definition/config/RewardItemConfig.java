package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Raw reward item fields read from YAML before validation. */
@Getter @Setter
public class RewardItemConfig {

    private String item;
    private String name;
    private List<RewardItemEnchantmentConfig> enchantments;

}
