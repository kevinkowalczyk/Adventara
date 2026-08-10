package de.htwsaar.stl.questplugin.minecraft.ability.skills.effects;

import de.htwsaar.stl.questplugin.ability.skills.model.SkillType;
import de.htwsaar.stl.questplugin.ability.skills.model.SkillValue;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
public class AttackDamageEffect implements SkillEffect {

    private static final double BASE_DAMAGE = 1.0;

    @Override
    public SkillType type() {
        return SkillType.ATTACK_DAMAGE;
    }

    @Override
    public void apply(Player player, SkillValue value) {
        AttributeInstance attribute = player.getAttribute(Attribute.ATTACK_DAMAGE);

        if (attribute == null) {
            return;
        }

        attribute.setBaseValue(BASE_DAMAGE * value.value());
    }
}