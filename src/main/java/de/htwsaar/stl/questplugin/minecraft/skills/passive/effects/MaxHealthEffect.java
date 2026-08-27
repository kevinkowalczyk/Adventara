package de.htwsaar.stl.questplugin.minecraft.skills.passive.effects;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;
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
    public void apply(Player player, AbilityValue value) {
        AttributeInstance attribute = player.getAttribute(Attribute.MAX_HEALTH);

        if (attribute == null) {
            return;
        }

        attribute.setBaseValue(BASE_HEALTH * value.value());
    }
}