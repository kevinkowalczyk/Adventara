package de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.strategy;

import de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.model.DamageContext;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.apache.logging.log4j.ThreadContext;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ThreadLocalRandom;

@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class DamageFeedbackService {

    private final JavaPlugin plugin;

    public void damage(DamageContext context) {
        spawnIndicator(
                context.getTarget(),
                String.format("-%.1f", context.getDamage()),
                NamedTextColor.RED
        );
    }

    public void heal(Player player, DamageContext context, double heal) {
        player.playSound(
                player.getLocation(),
                Sound.ENTITY_PHANTOM_BITE,
                1.0f,
                1.2f
        );

        player.playSound(
                player.getLocation(),
                Sound.ITEM_BOTTLE_FILL_DRAGONBREATH,
                0.8f,
                0.8f
        );

        context.getTarget().getWorld().spawnParticle(
                Particle.HEART,
                context.getTarget().getLocation().add(0, 1, 0),
                10,
                0.5,
                0.5,
                0.5,
                0.0
        );

        // example: "+2.0 ❤"
        spawnIndicator(
                context.getTarget(),
                String.format("+%.1f ❤", heal),
                NamedTextColor.GREEN
        );
    }

    public void criticalHit(Player player, DamageContext context) {
        player.playSound(
                player.getLocation(),
                Sound.ENTITY_PLAYER_ATTACK_CRIT,
                1.0f,
                1.0f
        );

        context.getTarget().getWorld().spawnParticle(
                Particle.CRIT,
                context.getTarget().getLocation().add(0, 1, 0),
                10,
                0.3,
                0.5,
                0.3,
                0.1
        );
    }

    private void spawnIndicator(Entity entity, String text, NamedTextColor color) {
        Component component = Component.text(text, color);

        double offsetX = ThreadLocalRandom.current().nextDouble(-0.5, 0.5);
        double offsetY = ThreadLocalRandom.current().nextDouble(0.8, 1.4);
        double offsetZ = ThreadLocalRandom.current().nextDouble(-0.5, 0.5);

        ArmorStand indicator = entity.getWorld().spawn(
                entity.getLocation().add(offsetX, offsetY, offsetZ),
                ArmorStand.class,
                stand -> {
                    stand.customName(component);
                    stand.setCustomNameVisible(true);
                    stand.setVisible(false);
                    stand.setGravity(false);
                    stand.setInvulnerable(true);
                    stand.setMarker(true);
                }
        );

        Bukkit.getScheduler().runTaskLater(
                plugin,
                indicator::remove,
                20L
        );
    }
}