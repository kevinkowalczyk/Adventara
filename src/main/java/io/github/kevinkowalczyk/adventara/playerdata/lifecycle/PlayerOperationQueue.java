package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import io.github.kevinkowalczyk.adventara.shared.application.async.Futures;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Runs asynchronous operations of one player strictly one after another.
 *
 * <p>Each player has an independent queue. An operation starts only after the previous one for
 * that player has completed, whether it succeeded or failed; a failure is still reported through
 * the failing operation's own future. Players with an empty queue hold no entry.</p>
 */
final class PlayerOperationQueue {

    /**
     * Completes normally when the most recently queued operation of the player has finished, whatever its
     * outcome. Only accessed while holding this queue's lock.
     */
    private final Map<UUID, CompletableFuture<Void>> tails = new HashMap<>();

    /**
     * Appends an operation to the player's queue.
     *
     * @param player the player whose queue receives the operation
     * @param operation creates the future of the actual work; invoked when it is this operation's turn
     * @return a future with the operation's own result or failure
     */
    <T> CompletableFuture<T> enqueue(UUID player, Supplier<CompletableFuture<T>> operation) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(operation, "operation");
        CompletableFuture<Void> submitted = new CompletableFuture<>();
        CompletableFuture<T> result;
        synchronized (this) {
            CompletableFuture<Void> previous = tails.getOrDefault(player, CompletableFuture.completedFuture(null));
            // Tails never complete exceptionally, so waiting for one cannot propagate a failure. Keep queue
            // bookkeeping atomic, but never invoke potentially blocking work here.
            result = previous.thenCombine(submitted, (previousDone, submission) -> null)
                    .thenCompose(ignored -> Futures.call(operation));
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
}
