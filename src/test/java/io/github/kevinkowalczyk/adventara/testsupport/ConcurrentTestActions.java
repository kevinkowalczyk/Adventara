package io.github.kevinkowalczyk.adventara.testsupport;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Starts competing cache operations together and propagates worker failures to JUnit. */
public final class ConcurrentTestActions {

    private ConcurrentTestActions() {
    }

    public static void runConcurrently(Runnable... actions) throws Exception {
        CountDownLatch ready = new CountDownLatch(actions.length);
        CountDownLatch start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(actions.length);
        try {
            List<Future<?>> workers = new ArrayList<>();
            for (Runnable action : actions) {
                workers.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Concurrent test did not start in time");
                    }
                    action.run();
                    return null;
                }));
            }
            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent test workers did not become ready");
            }
            start.countDown();
            for (Future<?> worker : workers) {
                worker.get(10, TimeUnit.SECONDS);
            }
        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }
}
