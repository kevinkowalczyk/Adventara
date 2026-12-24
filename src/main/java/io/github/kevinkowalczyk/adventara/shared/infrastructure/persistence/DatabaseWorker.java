package io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * The database thread, shared by the stores that use it. Its work runs one piece after the other in submission order.
 * <p>
 * It is not the only thread that writes to SQLite: the block tracker has its own, so that its long passes do not
 * delay logins. SQLite allows one writer at a time, so a write on either thread may wait for the other one, up to
 * the busy timeout set in {@link SqliteDataSources}.
 * <p>
 * Spring closes the stores before the worker, and {@link #close} waits for everything that was accepted. Only if
 * that takes longer than the close timeout is work given up: its futures fail, so whoever waits can say what was
 * lost.
 * <p>
 * Callers may rely only on the order of work for the same player, which PlayerOperationQueue provides. The global
 * order is a property of this single thread, not a contract: a worker with several threads for server databases
 * will keep only the per-player order.
 */
@Slf4j
@Component
public final class DatabaseWorker implements AutoCloseable {

    /** How long {@link #close} waits for the last pieces of work. */
    private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(30);

    private final Duration closeTimeout;
    private final ExecutorService thread;
    /** Everything that was accepted and is not done, in order. Also what the thread has just taken out of its queue. */
    private final Queue<Job<?>> open = new ConcurrentLinkedQueue<>();
    /** Whether the current thread is running a job of this worker. Saved and restored, so nested inline jobs work. */
    private final ThreadLocal<Boolean> running = ThreadLocal.withInitial(() -> false);

    @Autowired
    public DatabaseWorker() {
        this(CLOSE_TIMEOUT);
    }

    /** For tests, which do not want to wait that long. */
    DatabaseWorker(Duration closeTimeout) {
        this(closeTimeout, Executors.newSingleThreadExecutor(task -> new Thread(task, "Adventara-Database")));
    }

    /**
     * For tests and alternative thread setups. The executor must run the submitted tasks one at a time, in order.
     */
    public DatabaseWorker(Duration closeTimeout, ExecutorService thread) {
        this.closeTimeout = Objects.requireNonNull(closeTimeout, "closeTimeout");
        this.thread = Objects.requireNonNull(thread, "thread");
    }

    /** A piece of work and its future, so the future can still be completed if the work is never done. */
    private final class Job<T> implements Runnable {

        private final Supplier<T> work;
        /**
         * Whether it is decided what becomes of the work. The first one decides, and only one can be first: the
         * thread that begins it, or whoever cancels it or gives it up before. So work that was said to be lost
         * never begins after that.
         */
        private final AtomicBoolean decided = new AtomicBoolean();
        private final CompletableFuture<T> result = new CompletableFuture<>() {
            @Override
            public boolean cancel(boolean mayInterruptIfRunning) {
                decided.compareAndSet(false, true);
                return super.cancel(mayInterruptIfRunning);
            }
        };

        private Job(Supplier<T> work) {
            this.work = work;
        }

        @Override
        public void run() {
            // The flag also covers the callbacks of the result: completing it runs them on this thread.
            boolean outer = running.get();
            running.set(true);
            try {
                if (decided.compareAndSet(false, true)) {
                    result.complete(work.get());
                }
            } catch (Throwable failure) {
                result.completeExceptionally(failure);
            } finally {
                running.set(outer);
                open.remove(this);
            }
        }

        /** @return {@code true} if the work never began, {@code false} if it had begun and may be incomplete */
        private boolean giveUp() {
            boolean neverBegan = decided.compareAndSet(false, true);
            result.completeExceptionally(new IllegalStateException(neverBegan
                    ? "The database was closed before this was written"
                    : "The database did not finish this in time, it may not be written"));
            return neverBegan;
        }
    }

    /**
     * Runs the work after everything that was submitted before. Work that fails completes its future with the
     * failure and does not keep the next piece from running. Work whose future was cancelled before its turn
     * never runs.
     *
     * @return the result of the work, completed on the database thread; failed, not thrown, if the worker is closed
     *         or had to give the work up while closing
     */
    public <T> CompletableFuture<T> submit(Supplier<T> work) {
        Job<T> job = new Job<>(Objects.requireNonNull(work, "work"));
        open.add(job);
        try {
            thread.execute(job);
        } catch (RejectedExecutionException closed) {
            open.remove(job);
            return CompletableFuture.failedFuture(new IllegalStateException("The database worker is closed", closed));
        }
        return job.result;
    }

    /** Like {@link #submit}, for work without a result. */
    public CompletableFuture<Void> execute(Runnable work) {
        Objects.requireNonNull(work, "work");
        return submit(() -> {
            work.run();
            return null;
        });
    }

    /**
     * @return {@code true} if the calling thread is running a job of this worker, which is also the case when the
     *         executor runs the job inline
     */
    public boolean isWorkerThread() {
        return running.get();
    }

    /**
     * Submits the work and waits for its result. Failures are rethrown as they were thrown by the work.
     * <p>
     * Called from a job of this worker it throws at once instead of waiting: the work could only run after the
     * current job, so waiting would block forever. It never runs the work inline.
     */
    public <T> T call(Supplier<T> work) {
        if (isWorkerThread()) {
            throw new IllegalStateException(
                    "Called from a database job, which would wait for itself; the work would never run");
        }
        try {
            return submit(work).join();
        } catch (CompletionException failure) {
            Throwable cause = failure.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw failure;
        }
    }

    /**
     * Waits until everything that was submitted is done. Called when the plugin stops. An interrupt does not end
     * the waiting, because that would lose data; it is kept for the caller.
     */
    @Override
    public void close() {
        thread.shutdown();
        if (awaitAll()) {
            return;
        }
        thread.shutdownNow();
        // Not what shutdownNow() returns: that is only the queue, without what the thread is about to begin.
        int lost = 0;
        for (Job<?> job : open) {
            if (job.giveUp()) {
                lost++;
            }
        }
        log.error("Gave up after {} s: {} pieces of work were not done, and one may be incomplete",
                closeTimeout.toSeconds(), lost);
    }

    /** @return {@code false} if the time is over */
    private boolean awaitAll() {
        long deadline = System.nanoTime() + closeTimeout.toNanos();
        boolean interrupted = false;
        try {
            while (true) {
                try {
                    return thread.awaitTermination(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
                } catch (InterruptedException exception) {
                    interrupted = true;
                }
            }
        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
