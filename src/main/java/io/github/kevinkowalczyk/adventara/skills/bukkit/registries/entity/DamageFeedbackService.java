package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity;

import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.model.DamageContext;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleBinaryOperator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.beans.factory.annotation.Autowired;

@org.springframework.stereotype.Component
public class DamageFeedbackService {

    private final JavaPlugin plugin;
    private final DoubleBinaryOperator randomDouble;

    @Autowired
    public DamageFeedbackService(JavaPlugin plugin) {
        this(plugin, (origin, bound) -> ThreadLocalRandom.current().nextDouble(origin, bound));
    }

    /** Allows deterministic indicator offsets in tests. */
    DamageFeedbackService(JavaPlugin plugin, DoubleBinaryOperator randomDouble) {
        this.plugin = plugin;
        this.randomDouble = Objects.requireNonNull(randomDouble, "randomDouble");
    }

    public void damage(DamageContext context) {
        if (context.isCritical()) {
            spawnIndicator(
                    context.getTarget(),
                    String.format("✦ -%.1f", context.getDamage()),
                    NamedTextColor.GOLD
            );
        } else {
            spawnIndicator(
                    context.getTarget(),
                    String.format("-%.1f", context.getDamage()),
                    NamedTextColor.RED
            );
        }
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

        double offsetX = randomDouble.applyAsDouble(-0.5, 0.5);
        double offsetY = randomDouble.applyAsDouble(0.8, 1.4);
        double offsetZ = randomDouble.applyAsDouble(-0.5, 0.5);

        TextDisplay indicator = entity.getWorld().spawn(
                entity.getLocation().add(offsetX, offsetY, offsetZ),
                TextDisplay.class,
                display -> {
                    display.text(component);
                    display.setBillboard(Display.Billboard.CENTER);
                    display.setSeeThrough(true);
                    display.setShadowed(false);
                    display.setDefaultBackground(false);
                    display.setPersistent(false);
                }
        );

        entity.getScheduler().runDelayed(
                plugin,
                s -> indicator.remove(),
                null,
                20L
        );
    }
}
