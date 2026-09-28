package de.htwsaar.stl.adventara.skills.bukkit.progressbar;


import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.skills.domain.events.ExperienceGainEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class SkillFeedbackListener {

    private final EventBus eventBus;
    private final JavaPlugin plugin;
    private final BossBarTracker barTracker;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void onPlayerLeft(PlayerLeftEvent event) {
        barTracker.removePlayer(event.getPlayer());
    }

    @Subscribe
    public void onExperienceGain(ExperienceGainEvent event) {
        Bukkit.getScheduler().runTask(plugin, () ->
                handle(event)
        );
    }

    private void handle(ExperienceGainEvent event) {
        Player player = Bukkit.getPlayer(event.getPlayer());

        if (player == null) {
            return;
        }

        if (event.getResult().leveledUp()) {
            handleLevelUp(player, event);
        }

        barTracker.updateProgressBar(player, event);
    }

    private void handleLevelUp(Player player, ExperienceGainEvent event) {
        player.sendMessage("§a[" + event.getSkillType() + "] Level up! Now Level "
                + event.getResult().newLevel());
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.3f, 1f);
    }
}