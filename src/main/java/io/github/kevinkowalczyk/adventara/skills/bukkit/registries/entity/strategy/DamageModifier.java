package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.strategy;

import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.model.DamageContext;
import org.bukkit.entity.Player;

public interface DamageModifier {

    boolean supports(Player player, DamageContext context);

    void modify(Player player, DamageContext context);

}