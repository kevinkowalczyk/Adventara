package io.github.kevinkowalczyk.adventara.skills.bukkit.passive.effects;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
public class MaxHealthEffect implements AbilityEffect {

    private static final double BASE_HEALTH = 20.0;

    @Override
    public AbilityType type() {
        return AbilityType.MAX_HEALTH;
    }

    @Override
    public boolean apply(Player player, AbilityValue value) {
        AttributeInstance attribute = player.getAttribute(Attribute.MAX_HEALTH);

        if (attribute == null) {
            return false;
        }

        attribute.setBaseValue(BASE_HEALTH * value.value());
        return true;
    }
}
