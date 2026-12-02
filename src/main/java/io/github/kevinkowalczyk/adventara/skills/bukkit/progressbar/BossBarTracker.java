package io.github.kevinkowalczyk.adventara.skills.bukkit.progressbar;

import io.github.kevinkowalczyk.adventara.bukkit.coalescing.PlayerTaskCoalescer;
import io.github.kevinkowalczyk.adventara.skills.domain.events.ExperienceGainEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.experience.Experience;
import io.github.kevinkowalczyk.adventara.skills.domain.model.LevelUpResult;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class BossBarTracker {

    private static final long BOSS_BAR_HIDE_DELAY_TICKS = 60L; // 3 Seconds

    private final Map<UUID, BossBarState> states = new ConcurrentHashMap<>();
    private final Map<UUID, ExperienceGainEvent> pendingEvents = new ConcurrentHashMap<>();

    private final PlayerTaskCoalescer coalescer;
    private final JavaPlugin plugin;

    @PreDestroy
    private void teardown() {
        states.forEach((playerId, state) -> {
            state.cancelHideTask();

            Player player = Bukkit.getPlayer(playerId);

            if (player != null) {
                player.hideBossBar(state.bar);
            }
        });

        states.clear();
    }

    public void queueUpdate(
            Player player,
            ExperienceGainEvent event
    ) {
        UUID playerId = player.getUniqueId();

        pendingEvents.put(playerId, event);

        coalescer.scheduleNextTick(
                player,
                PlayerTaskCoalescer.Channel.BOSS_BAR,
                () -> {
                    ExperienceGainEvent latest = pendingEvents.remove(playerId);

                    if (latest != null) {
                        updateProgressBar(player, latest);
                    }
                }
        );
    }

    public void removePlayer(UUID playerId) {
        BossBarState state = states.remove(playerId);

        if (state != null) {
            state.cancelHideTask();
        }
    }

    private void updateProgressBar(Player player, ExperienceGainEvent event) {
        UUID playerId = player.getUniqueId();
        LevelUpResult result = event.getResult();

        BossBarState state = states.get(playerId);

        if (state == null) {
            BossBar bar = BossBar.bossBar(
                    Component.text(event.getSkillType().toString()),
                    0f,
                    colorFor(event.getSkillType()),
                    BossBar.Overlay.PROGRESS
            );

            state = new BossBarState(bar);
            states.put(playerId, state);

            player.showBossBar(bar);
        }

        BossBar bar = state.bar();

        bar.color(colorFor(event.getSkillType()));

        float progress = calculateProgress(result);

        bar.progress(progress);

        bar.name(
                Component.text(
                        event.getSkillType()
                                + "  Lvl " + result.newLevel()
                                + "  ("
                                + Experience.format(result.currentExperience())
                                + "/"
                                + Experience.format(result.experienceToNextLevel())
                                + ")"
                )
        );

        scheduleHide(player, playerId, state);
    }

    private float calculateProgress(LevelUpResult result) {
        if (result.experienceToNextLevel() <= 0) {
            return 1f;
        }

        return Math.clamp(
                (float) result.currentExperience()
                        / result.experienceToNextLevel(),
                0f,
                1f
        );
    }

    private BossBar.Color colorFor(SkillType skillType) {
        return switch (skillType) {
            case MINING ->  BossBar.Color.BLUE;
            case WOODCUTTING -> BossBar.Color.GREEN;
            case COMBAT ->  BossBar.Color.RED;
            default -> BossBar.Color.WHITE;
        };
    }

    private void scheduleHide(
            Player player,
            UUID playerId,
            BossBarState state
    ) {
        state.cancelHideTask();

        ScheduledTask task = player.getScheduler().runDelayed(
                plugin,
                ignored -> {
                    BossBarState current = states.get(playerId);

                    if (current != state) {
                        return;
                    }

                    states.remove(playerId);

                    player.hideBossBar(state.bar);

                    state.clearHideTask();
                },
                null,
                BOSS_BAR_HIDE_DELAY_TICKS
        );

        state.setHideTask(task);
    }

    private static final class BossBarState {

        private final BossBar bar;
        private ScheduledTask hideTask;

        private BossBarState(BossBar bar) {
            this.bar = bar;
        }

        private BossBar bar() {
            return bar;
        }

        private void setHideTask(ScheduledTask task) {
            cancelHideTask();
            this.hideTask = task;
        }

        private void clearHideTask() {
            this.hideTask = null;
        }

        private void cancelHideTask() {
            if (hideTask != null) {
                hideTask.cancel();
                hideTask = null;
            }
        }
    }
}
