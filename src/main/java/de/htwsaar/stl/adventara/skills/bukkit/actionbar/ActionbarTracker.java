package de.htwsaar.stl.adventara.skills.bukkit.actionbar;

import de.htwsaar.stl.adventara.GuiTextFormat;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
public class ActionbarTracker {

    private final JavaPlugin plugin;

    public void displayActionbar(UUID playerId, AbilityType abilityType, int seconds) {
        final Player player = Bukkit.getPlayer(playerId);

        if (player == null) {
            return;
        }

        final AtomicInteger timeLeft = new AtomicInteger(seconds);

        player.getScheduler().runAtFixedRate(
                plugin,
                scheduledTask -> {
                    int currentSeconds = timeLeft.getAndDecrement();

                    if (!player.isOnline() || currentSeconds <= 0) {
                        scheduledTask.cancel();
                        if (player.isOnline()) {
                            player.sendActionBar(Component.empty());
                        }
                        return;
                    }

                    player.sendActionBar(
                            Component.text(GuiTextFormat.formatEnumName(abilityType.name()) + " • " + currentSeconds + "s", NamedTextColor.GREEN)
                    );
                },
                null, // Optional
                1L,
                20L
        );
    }
}