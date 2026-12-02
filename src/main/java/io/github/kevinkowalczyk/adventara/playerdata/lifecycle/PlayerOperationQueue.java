package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Runs asynchronous operations of one player strictly one after another.
 *
 * <p>Each player has an independent queue. An operation starts only after the previous one for
 * that player has completed, whether it succeeded or failed; a failure is still reported through
 * the failing operation's own future. Players with an empty queue hold no entry.</p>
 */
final class PlayerOperationQueue {

    /** Completes when the most recently queued operation of the player has finished. */
    private final Map<UUID, CompletableFuture<Void>> tails = new ConcurrentHashMap<>();

    /**
     * Appends an operation to the player's queue.
     *
     * @param player the player whose queue receives the operation
     * @param operation creates the future of the actual work; invoked when it is this operation's turn
     * @return a future with the operation's own result or failure
     */
    <T> CompletableFuture<T> enqueue(UUID player, Supplier<CompletableFuture<T>> operation) {
        CompletableFuture<Void> submitted = new CompletableFuture<>();
        CompletableFuture<T> result;
        synchronized (this) {
            CompletableFuture<Void> previous = tails.getOrDefault(player, CompletableFuture.completedFuture(null));
            // Keep queue bookkeeping atomic, but never invoke potentially blocking work here.
            result = previous.handle((ignored, failure) -> null)
                    .thenCombine(submitted, (previousResult, submission) -> null)
                    .thenCompose(ignored -> invoke(operation));
            CompletableFuture<Void> tail = result.handle((ignored, failure) -> null);
            tails.put(player, tail);
            tail.whenComplete((ignored, failure) -> removeTail(player, tail));
        }
        submitted.complete(null);
        return result;
    }

    private synchronized void removeTail(UUID player, CompletableFuture<Void> tail) {
        tails.remove(player, tail);
    }

    /** Turns synchronous exceptions while creating the operation into a failed future. */
    private static <T> CompletableFuture<T> invoke(Supplier<CompletableFuture<T>> operation) {
        try {
            return operation.get();
        } catch (Throwable throwable) {
            return CompletableFuture.failedFuture(throwable);
        }
    }
}
