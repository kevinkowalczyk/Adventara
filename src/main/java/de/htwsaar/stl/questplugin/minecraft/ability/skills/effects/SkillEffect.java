package de.htwsaar.stl.questplugin.minecraft.ability.skills.effects;

import de.htwsaar.stl.questplugin.ability.skills.model.SkillType;
import de.htwsaar.stl.questplugin.ability.skills.model.SkillValue;
import org.bukkit.entity.Player;

/**
 * Permanent Changes like Max Health, Attack Damage, ...
 */
public interface SkillEffect {

    SkillType type();

    void apply(Player player, SkillValue value);

}
