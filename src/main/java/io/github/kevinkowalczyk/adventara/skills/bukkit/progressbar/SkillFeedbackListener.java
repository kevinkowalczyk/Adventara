package io.github.kevinkowalczyk.adventara.skills.bukkit.progressbar;

import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.skills.domain.events.ExperienceGainEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.greenrobot.eventbus.Subscribe;

@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class SkillFeedbackListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final JavaPlugin plugin;
    private final BossBarTracker barTracker;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onPlayerLeave(PlayerLeftEvent event) {
        barTracker.removePlayer(event.getPlayer());
    }

    @Subscribe
    public void onExperienceGain(ExperienceGainEvent event) {
        Player player = Bukkit.getPlayer(event.getPlayer());

        if (player == null) {
            return;
        }

        if (event.getResult().leveledUp()) {
            player.getScheduler().run(
                    plugin,
                    ignored -> handleLevelUp(player, event),
                    null
            );
        }

        barTracker.queueUpdate(player, event);
    }

    private void handleLevelUp(Player player, ExperienceGainEvent event) {
        player.sendMessage(
                Component.text()
                        .append(Component.text("[", NamedTextColor.DARK_GREEN))
                        .append(Component.text(
                                event.getSkillType().toString(),
                                NamedTextColor.GREEN
                        ))
                        .append(Component.text("] Level up! ", NamedTextColor.GREEN))
                        .append(Component.text("Now Level ", NamedTextColor.GRAY))
                        .append(Component.text(
                                event.getResult().newLevel(),
                                NamedTextColor.GREEN
                        ))
                        .build()
        );
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.3f, 1f);
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
