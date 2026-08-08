package de.htwsaar.stl.questplugin.minecraft.ability;


import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.abilities.ExperienceGainEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class AbilityFeedbackListener {

    private final EventBus eventBus;
    private final JavaPlugin plugin;
    private final Map<UUID, Integer> amount = new HashMap<>();
    private final Map<UUID, BukkitTask> tasks = new HashMap<>();

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void onExperienceGain(ExperienceGainEvent event) {
        Player player = Bukkit.getPlayer(event.getPlayer());

        if (player == null) {
            return;
        }

        amount.computeIfAbsent(player.getUniqueId(), k -> 0);
        amount.merge(event.getPlayer(), 1, Integer::sum);

        // Player gained Experience again. Cancel the reset.
        if (tasks.containsKey(player.getUniqueId())) {
            tasks.get(player.getUniqueId()).cancel();
        }

        if (event.getLevelUpResult().leveledUp()) {
            player.sendMessage("§a[" + event.getAbilityType() + "] Level up! Now Level " + event.getLevelUpResult().newLevel());
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.3f, 1f);

        } else {
            System.out.println("Current player amount: " + amount.get(player.getUniqueId()));
            player.sendActionBar(Component.text("+" + amount.get(event.getPlayer()) + " " + event.getAbilityType() + " XP"));

            // Reset the players amount after the Action bar is gone
            tasks.put(event.getPlayer(),
                    Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        amount.remove(event.getPlayer());
                    }, 60L)
            );
        }
    }
}