package de.htwsaar.stl.adventara.skills.bukkit.progressbar;

import de.htwsaar.stl.adventara.skills.domain.events.ExperienceGainEvent;
import de.htwsaar.stl.adventara.skills.domain.experience.Experience;
import de.htwsaar.stl.adventara.skills.domain.model.LevelUpResult;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class BossBarTracker {

    private static final long BOSS_BAR_HIDE_DELAY_TICKS = 60L; // 3 Seconds

    private final JavaPlugin plugin;
    private final Map<UUID, BossBar> progressBars = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> hideTasks = new ConcurrentHashMap<>();

    public void updateProgressBar(Player player, ExperienceGainEvent event) {
        UUID playerId = player.getUniqueId();
        LevelUpResult result = event.getResult();

        BossBar bar = progressBars.computeIfAbsent(playerId, k -> {
            BossBar created = BossBar.bossBar(
                    net.kyori.adventure.text.Component.text(event.getSkillType().toString()),
                    0f,
                    colorFor(event.getSkillType()),
                    BossBar.Overlay.PROGRESS
            );
            player.showBossBar(created);
            return created;
        });

        // Needed - if we switch from Mining -> Woodcutting bar it skips the
        // ifAbsent, therefore the Color doesn't get changed. We now make sure to change it.
        bar.color(colorFor(event.getSkillType()));

        float progress = result.experienceToNextLevel() <= 0
                ? 1f
                : (float) result.currentExperience() / result.experienceToNextLevel();
        progress = Math.clamp(progress, 0f, 1f);

        bar.progress(progress);
        bar.name(net.kyori.adventure.text.Component.text(
                event.getSkillType() + "  Lvl " + result.newLevel()
                        + "  (" + Experience.format(result.currentExperience()) + "/"
                        + Experience.format(result.experienceToNextLevel()) + ")"
        ));

        scheduleHide(player, playerId);
    }

    public void removePlayer(UUID player) {
        progressBars.remove(player);

        BukkitTask task = hideTasks.remove(player);
        if (task != null) {
            task.cancel();
        }
    }

    private BossBar.Color colorFor(SkillType skillType) {
        return switch (skillType) {
            case MINING ->  BossBar.Color.BLUE;
            case WOODCUTTING -> BossBar.Color.GREEN;
            case COMBAT ->  BossBar.Color.RED;
            default -> BossBar.Color.WHITE;
        };
    }

    private void scheduleHide(Player player, UUID playerId) {
        BukkitTask existing = hideTasks.get(playerId);
        if (existing != null) {
            existing.cancel();
        }

        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            BossBar bar = progressBars.remove(playerId);
            if (bar != null) {
                player.hideBossBar(bar);
            }
            hideTasks.remove(playerId);
        }, BOSS_BAR_HIDE_DELAY_TICKS);

        hideTasks.put(playerId, task);
    }
}
