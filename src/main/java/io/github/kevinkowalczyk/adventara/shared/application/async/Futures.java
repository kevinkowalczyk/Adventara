package io.github.kevinkowalczyk.adventara.shared.application.async;

import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Static helpers for {@link CompletableFuture}s that are repeated across features. */
public final class Futures {

    private Futures() {
    }

    /**
     * Completes after every given future has completed. Fails if any of them failed, but still
     * waits for the others first.
     */
    public static CompletableFuture<Void> allOf(Collection<? extends CompletableFuture<?>> futures) {
        return CompletableFuture.allOf(futures.toArray(CompletableFuture<?>[]::new));
    }

    /**
     * Runs the operation and returns its future. A synchronous {@link RuntimeException} becomes a
     * failed future, so callers see one failure path. Errors are not caught.
     */
    public static <T> CompletableFuture<T> call(Supplier<CompletableFuture<T>> operation) {
        try {
            return operation.get();
        } catch (RuntimeException failure) {
            return CompletableFuture.failedFuture(failure);
        }
    }
}
