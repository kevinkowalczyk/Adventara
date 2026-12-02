package io.github.kevinkowalczyk.adventara.skills.bukkit.passive.effects;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
public class AttackDamageEffect implements AbilityEffect {

    private static final double BASE_DAMAGE = 1.0;

    @Override
    public AbilityType type() {
        return AbilityType.ATTACK_DAMAGE;
    }

    @Override
    public boolean apply(Player player, AbilityValue value) {
        AttributeInstance attribute = player.getAttribute(Attribute.ATTACK_DAMAGE);

        if (attribute == null) {
            return false;
        }

        attribute.setBaseValue(BASE_DAMAGE * value.value());
        return true;
    }
}
