package de.htwsaar.stl.adventara.skills.bukkit.registries.entity.strategy;

import de.htwsaar.stl.adventara.skills.bukkit.registries.entity.model.DamageContext;
import org.bukkit.entity.Player;

public interface DamageEffect {

    boolean supports(Player player, DamageContext context);

    void apply(Player player, DamageContext context);
}
