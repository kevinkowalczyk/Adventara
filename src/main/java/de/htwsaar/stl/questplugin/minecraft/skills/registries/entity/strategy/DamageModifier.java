package de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.strategy;

import de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.model.DamageContext;
import org.bukkit.entity.Player;

public interface DamageModifier {

    boolean supports(Player player, DamageContext context);

    void modify(Player player, DamageContext context);

}