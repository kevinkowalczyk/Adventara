package io.github.kevinkowalczyk.adventara.bukkit;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Uses Paper's ownership-aware schedulers on both Paper and Folia. */
@Component
@RequiredArgsConstructor
public class BukkitPlatformTaskScheduler implements PlatformTaskScheduler {

    private final JavaPlugin plugin;

    @Override
    public void executeGlobal(Runnable task) {
        Bukkit.getGlobalRegionScheduler().execute(plugin, Objects.requireNonNull(task, "task"));
    }

    @Override
    public TaskHandle executeAsync(Runnable task) {
        Objects.requireNonNull(task, "task");
        ScheduledTask scheduled = Bukkit.getAsyncScheduler().runNow(plugin, ignored -> task.run());
        return new PaperTaskHandle(scheduled);
    }

    @Override
    public TaskHandle scheduleAsync(Duration delay, Runnable task) {
        Objects.requireNonNull(task, "task");
        long delayNanos = nonNegativeNanos(delay, "delay");
        if (delayNanos == 0) {
            return executeAsync(task);
        }
        ScheduledTask scheduled = Bukkit.getAsyncScheduler().runDelayed(
                plugin, ignored -> task.run(), delayNanos, TimeUnit.NANOSECONDS);
        return new PaperTaskHandle(scheduled);
    }

    @Override
    public TaskHandle scheduleAsyncAtFixedRate(Duration initialDelay, Duration period, Runnable task) {
        Objects.requireNonNull(task, "task");
        long initialDelayNanos = nonNegativeNanos(initialDelay, "initialDelay");
        long periodNanos = nonNegativeNanos(period, "period");
        if (periodNanos == 0) {
            throw new IllegalArgumentException("period must be positive");
        }
        ScheduledTask scheduled = Bukkit.getAsyncScheduler().runAtFixedRate(
                plugin, ignored -> task.run(), initialDelayNanos, periodNanos, TimeUnit.NANOSECONDS);
        return new PaperTaskHandle(scheduled);
    }

    @Override
    public boolean executeForPlayer(UUID playerId, Runnable task) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(task, "task");
        Player player = Bukkit.getPlayer(playerId);
        return player != null && player.getScheduler().execute(plugin, task, null, 1L);
    }

    @Override
    public boolean executeAt(UUID worldId, int x, int z, Runnable task) {
        Objects.requireNonNull(worldId, "worldId");
        Objects.requireNonNull(task, "task");
        World world = Bukkit.getWorld(worldId);
        if (world == null) {
            return false;
        }
        // RegionScheduler takes chunk coordinates; signed shifts also handle negative positions.
        Bukkit.getRegionScheduler().execute(plugin, world, x >> 4, z >> 4, task);
        return true;
    }

    private static long nonNegativeNanos(Duration duration, String name) {
        Objects.requireNonNull(duration, name);
        if (duration.isNegative()) {
            throw new IllegalArgumentException(name + " must not be negative");
        }
        return duration.toNanos();
    }

    private record PaperTaskHandle(ScheduledTask task) implements TaskHandle {

        @Override
        public void cancel() {
            task.cancel();
        }

        @Override
        public boolean isCancelled() {
            return task.isCancelled();
        }
    }

}
