package de.htwsaar.stl.questplugin.minecraft.skills.passive.effects;

import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityValue;
import org.bukkit.entity.Player;

/**
 * Permanent Changes like Max Health, Attack Damage, ...
 */
public interface AbilityEffect {

    AbilityType type();

    void apply(Player player, AbilityValue value);

}
