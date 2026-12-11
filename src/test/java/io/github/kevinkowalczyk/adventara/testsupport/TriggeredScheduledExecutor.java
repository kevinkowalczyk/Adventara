package io.github.kevinkowalczyk.adventara.testsupport;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.Callable;
import java.util.concurrent.Delayed;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * A {@link ScheduledExecutorService} whose immediate work runs on a real single thread, but whose
 * delayed work waits until the test calls {@link #runScheduledTasks()}. Tests of retry delays then
 * take milliseconds instead of waiting out the real delay.
 */
public final class TriggeredScheduledExecutor extends AbstractExecutorService implements ScheduledExecutorService {

    private final ExecutorService thread = Executors.newSingleThreadExecutor();
    private final List<TriggeredTask<?>> scheduled = new ArrayList<>();

    /** Waits until delayed work has been scheduled, for at most {@code timeout}. */
    public synchronized boolean awaitScheduledTask(Duration timeout) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (pendingCount() == 0) {
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) {
                return false;
            }
            TimeUnit.NANOSECONDS.timedWait(this, remaining);
        }
        return true;
    }

    /** Hands every pending delayed task to the worker thread, as if its delay had passed. */
    public void runScheduledTasks() {
        List<TriggeredTask<?>> due;
        synchronized (this) {
            due = List.copyOf(scheduled);
            scheduled.clear();
        }
        due.stream().filter(task -> !task.isCancelled()).forEach(thread::execute);
    }

    @Override
    public void execute(Runnable command) {
        thread.execute(command);
    }

    @Override
    public ScheduledFuture<?> schedule(Runnable command, long delay, TimeUnit unit) {
        return enqueue(new TriggeredTask<>(Executors.callable(command, null), unit.toNanos(delay)));
    }

    @Override
    public <V> ScheduledFuture<V> schedule(Callable<V> callable, long delay, TimeUnit unit) {
        return enqueue(new TriggeredTask<>(callable, unit.toNanos(delay)));
    }

    @Override
    public ScheduledFuture<?> scheduleAtFixedRate(Runnable command, long initialDelay, long period, TimeUnit unit) {
        throw new UnsupportedOperationException("periodic tasks are not supported");
    }

    @Override
    public ScheduledFuture<?> scheduleWithFixedDelay(Runnable command, long initialDelay, long delay, TimeUnit unit) {
        throw new UnsupportedOperationException("periodic tasks are not supported");
    }

    @Override
    public void shutdown() {
        thread.shutdown();
    }

    @Override
    public List<Runnable> shutdownNow() {
        synchronized (this) {
            scheduled.clear();
        }
        return thread.shutdownNow();
    }

    @Override
    public boolean isShutdown() {
        return thread.isShutdown();
    }

    @Override
    public boolean isTerminated() {
        return thread.isTerminated();
    }

    @Override
    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return thread.awaitTermination(timeout, unit);
    }

    private synchronized <V> ScheduledFuture<V> enqueue(TriggeredTask<V> task) {
        scheduled.add(task);
        notifyAll();
        return task;
    }

    private int pendingCount() {
        return (int) scheduled.stream().filter(task -> !task.isCancelled()).count();
    }

    private static final class TriggeredTask<V> extends FutureTask<V> implements ScheduledFuture<V> {

        private final long delayNanos;

        private TriggeredTask(Callable<V> callable, long delayNanos) {
            super(callable);
            this.delayNanos = delayNanos;
        }

        @Override
        public long getDelay(TimeUnit unit) {
            return unit.convert(delayNanos, TimeUnit.NANOSECONDS);
        }

        @Override
        public int compareTo(Delayed other) {
            return Long.compare(getDelay(TimeUnit.NANOSECONDS), other.getDelay(TimeUnit.NANOSECONDS));
        }
    }
}
