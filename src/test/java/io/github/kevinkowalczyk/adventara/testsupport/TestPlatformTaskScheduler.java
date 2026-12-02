package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.TaskHandle;
import java.time.Duration;
import java.util.Comparator;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.UUID;

/**
 * Deterministic, single-threaded test adapter. Ownership callbacks run immediately;
 * background tasks run only when the test explicitly advances the virtual clock.
 * Exceptions propagate to the test. No Minecraft classes or worker threads are used.
 */
public class TestPlatformTaskScheduler implements PlatformTaskScheduler {

    private final PriorityQueue<TestTask> scheduledTasks = new PriorityQueue<>(
            Comparator.comparingLong((TestTask task) -> task.dueAtNanos)
                    .thenComparingLong(task -> task.sequence));
    private long currentTimeNanos;
    private long nextSequence;
    private boolean advancingTime;

    @Override
    public void executeGlobal(Runnable task) {
        Objects.requireNonNull(task, "task").run();
    }

    @Override
    public boolean executeForPlayer(UUID playerId, Runnable task) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(task, "task").run();
        return true;
    }

    @Override
    public boolean executeAt(UUID worldId, int x, int z, Runnable task) {
        Objects.requireNonNull(worldId, "worldId");
        Objects.requireNonNull(task, "task").run();
        return true;
    }

    @Override
    public TaskHandle executeAsync(Runnable task) {
        return scheduleAsync(Duration.ZERO, task);
    }

    @Override
    public TaskHandle scheduleAsync(Duration delay, Runnable task) {
        Objects.requireNonNull(task, "task");
        return enqueue(nonNegativeNanos(delay, "delay"), 0, task);
    }

    @Override
    public TaskHandle scheduleAsyncAtFixedRate(Duration initialDelay, Duration period, Runnable task) {
        Objects.requireNonNull(task, "task");
        long initialDelayNanos = nonNegativeNanos(initialDelay, "initialDelay");
        long periodNanos = nonNegativeNanos(period, "period");
        if (periodNanos == 0) {
            throw new IllegalArgumentException("period must be positive");
        }
        return enqueue(initialDelayNanos, periodNanos, task);
    }

    /** Runs all background tasks currently due, including immediate async tasks. */
    public void runPendingTasks() {
        advanceTimeBy(Duration.ZERO);
    }

    /** Runs due tasks chronologically through the end of the requested interval. */
    public void advanceTimeBy(Duration elapsed) {
        if (advancingTime) {
            throw new IllegalStateException("Cannot advance the clock from inside a running task");
        }
        long targetTime = Math.addExact(currentTimeNanos, nonNegativeNanos(elapsed, "elapsed"));
        advancingTime = true;
        try {
            while (!scheduledTasks.isEmpty() && scheduledTasks.peek().dueAtNanos <= targetTime) {
                TestTask task = scheduledTasks.remove();
                currentTimeNanos = task.dueAtNanos;
                task.run();
            }
            currentTimeNanos = targetTime;
        } finally {
            advancingTime = false;
        }
    }

    private TaskHandle enqueue(long delayNanos, long periodNanos, Runnable task) {
        TestTask scheduled = new TestTask(task, Math.addExact(currentTimeNanos, delayNanos),
                periodNanos, nextSequence++);
        scheduledTasks.add(scheduled);
        return scheduled;
    }

    private static long nonNegativeNanos(Duration duration, String name) {
        Objects.requireNonNull(duration, name);
        if (duration.isNegative()) {
            throw new IllegalArgumentException(name + " must not be negative");
        }
        return duration.toNanos();
    }

    private final class TestTask implements TaskHandle {
        private final Runnable action;
        private final long periodNanos;
        private final long sequence;
        private long dueAtNanos;
        private boolean cancelled;
        private boolean running;
        private boolean finished;

        private TestTask(Runnable action, long dueAtNanos, long periodNanos, long sequence) {
            this.action = action;
            this.dueAtNanos = dueAtNanos;
            this.periodNanos = periodNanos;
            this.sequence = sequence;
        }

        private void run() {
            running = true;
            try {
                action.run();
            } finally {
                running = false;
                if (periodNanos > 0 && !cancelled) {
                    dueAtNanos = Math.addExact(dueAtNanos, periodNanos);
                    scheduledTasks.add(this);
                } else {
                    finished = true;
                }
            }
        }

        @Override
        public void cancel() {
            if (!finished && (!running || periodNanos > 0)) {
                cancelled = true;
                scheduledTasks.remove(this);
            }
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }
    }
}
