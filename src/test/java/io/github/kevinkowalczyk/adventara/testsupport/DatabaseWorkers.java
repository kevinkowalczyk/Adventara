package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

/** Database workers for tests, with a short close timeout so a stuck test fails fast. */
public final class DatabaseWorkers {

    private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(1);

    private DatabaseWorkers() {
    }

    /** A worker that runs every piece of work at once, on the thread that submits it. */
    public static DatabaseWorker inline() {
        return new DatabaseWorker(CLOSE_TIMEOUT, new InlineExecutor());
    }

    /**
     * A worker whose work runs only when the test steps the executor. Closing it with work still queued gives that
     * work up at once, because nothing else would run it: run the queue before closing.
     */
    public static DatabaseWorker manual(ManualExecutor executor) {
        return new DatabaseWorker(CLOSE_TIMEOUT, new ManualService(executor));
    }

    private static final class InlineExecutor extends AbstractExecutorService {

        private volatile boolean shutdown;

        @Override
        public void execute(Runnable command) {
            if (shutdown) {
                throw new RejectedExecutionException("inline executor is shut down");
            }
            command.run();
        }

        @Override
        public void shutdown() {
            shutdown = true;
        }

        @Override
        public List<Runnable> shutdownNow() {
            shutdown = true;
            return List.of();
        }

        @Override
        public boolean isShutdown() {
            return shutdown;
        }

        @Override
        public boolean isTerminated() {
            return shutdown;
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) {
            return true; // nothing runs in the background
        }
    }

    private static final class ManualService extends AbstractExecutorService {

        private final ManualExecutor executor;
        private volatile boolean shutdown;

        private ManualService(ManualExecutor executor) {
            this.executor = executor;
        }

        @Override
        public void execute(Runnable command) {
            if (shutdown) {
                throw new RejectedExecutionException("manual executor is shut down");
            }
            executor.execute(command);
        }

        @Override
        public void shutdown() {
            shutdown = true;
        }

        @Override
        public List<Runnable> shutdownNow() {
            shutdown = true;
            return List.of();
        }

        @Override
        public boolean isShutdown() {
            return shutdown;
        }

        @Override
        public boolean isTerminated() {
            return shutdown && executor.queuedTasks() == 0;
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) {
            return isTerminated(); // no thread to wait for, the test steps the executor itself
        }
    }
}
