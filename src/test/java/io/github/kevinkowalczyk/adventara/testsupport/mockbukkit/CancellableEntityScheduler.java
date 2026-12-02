package io.github.kevinkowalczyk.adventara.testsupport.mockbukkit;

import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.Objects;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Entity scheduler on top of MockBukkit's tick scheduler whose tasks can be cancelled.
 * MockBukkit 4.117.0 throws on {@code PaperScheduledTask#cancel()}, which every repeating
 * adapter task needs. Retired callbacks never run, because mocked entities are not retired.
 */
public final class CancellableEntityScheduler implements EntityScheduler {

    @Override
    public boolean execute(Plugin plugin, Runnable run, Runnable retired, long delay) {
        Objects.requireNonNull(run, "run");
        Bukkit.getScheduler().runTaskLater(plugin, run, Math.max(1L, delay));
        return true;
    }

    @Override
    public ScheduledTask run(Plugin plugin, Consumer<ScheduledTask> task, Runnable retired) {
        return runDelayed(plugin, task, retired, 1L);
    }

    @Override
    public ScheduledTask runDelayed(Plugin plugin, Consumer<ScheduledTask> task, Runnable retired, long delay) {
        Task scheduled = new Task(plugin, false);
        scheduled.bukkitTask = Bukkit.getScheduler().runTaskLater(plugin, () -> scheduled.run(task), Math.max(1L, delay));
        return scheduled;
    }

    @Override
    public ScheduledTask runAtFixedRate(Plugin plugin, Consumer<ScheduledTask> task, Runnable retired,
            long initialDelay, long period) {
        Task scheduled = new Task(plugin, true);
        scheduled.bukkitTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> scheduled.run(task),
                Math.max(1L, initialDelay), period);
        return scheduled;
    }

    private static final class Task implements ScheduledTask {

        private final Plugin plugin;
        private final boolean repeating;
        private BukkitTask bukkitTask;
        private ExecutionState state = ExecutionState.IDLE;

        private Task(Plugin plugin, boolean repeating) {
            this.plugin = plugin;
            this.repeating = repeating;
        }

        private void run(Consumer<ScheduledTask> task) {
            if (state == ExecutionState.CANCELLED) {
                return;
            }
            state = ExecutionState.RUNNING;
            task.accept(this);
            if (state == ExecutionState.RUNNING) {
                state = repeating ? ExecutionState.IDLE : ExecutionState.FINISHED;
            } else if (state == ExecutionState.CANCELLED_RUNNING) {
                state = ExecutionState.CANCELLED;
            }
        }

        @Override
        public Plugin getOwningPlugin() {
            return plugin;
        }

        @Override
        public boolean isRepeatingTask() {
            return repeating;
        }

        @Override
        public CancelledState cancel() {
            switch (state) {
                case CANCELLED, CANCELLED_RUNNING -> {
                    return repeating ? CancelledState.NEXT_RUNS_CANCELLED_ALREADY : CancelledState.CANCELLED_ALREADY;
                }
                case FINISHED -> {
                    return CancelledState.ALREADY_EXECUTED;
                }
                default -> {
                }
            }
            bukkitTask.cancel();
            if (state == ExecutionState.RUNNING) {
                state = ExecutionState.CANCELLED_RUNNING;
                return repeating ? CancelledState.NEXT_RUNS_CANCELLED : CancelledState.RUNNING;
            }
            state = ExecutionState.CANCELLED;
            return CancelledState.CANCELLED_BY_CALLER;
        }

        @Override
        public ExecutionState getExecutionState() {
            return state;
        }
    }
}
