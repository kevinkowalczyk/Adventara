package de.htwsaar.stl.questplugin.minecraft.listener;

import de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.EntityDamageHandlerRegistry;
import de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.model.DamageContext;
import de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.strategy.DamageFeedbackService;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EntityDamageListener implements Listener {

    private final EntityDamageHandlerRegistry registry;
    private final DamageFeedbackService feedbackService;

    @EventHandler
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        Entity target = event.getEntity();

        if (!(damager instanceof Player player)) {
            return;
        }

        double damage = event.getFinalDamage();

        DamageContext context = registry.calculate(player, target, damage);

        event.setDamage(context.getDamage());

        registry.applyEffects(player, context);

        feedbackService.damage(context);
    }
}