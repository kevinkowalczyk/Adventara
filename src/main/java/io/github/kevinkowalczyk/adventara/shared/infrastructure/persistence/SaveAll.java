package io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Saves a batch of cached player data on the database worker, for shutdown-style "save everything" calls.
 *
 * <p>The batch is collected inside the worker job, so it sees the cache as it is when the save runs. Every item is
 * attempted even if an earlier one failed. Failures are logged per player and then reported together in one
 * {@link IllegalStateException}, which keeps each original failure as a suppressed exception.</p>
 */
public final class SaveAll {

    private SaveAll() {
    }

    /**
     * Runs the batch on the worker and waits for it.
     *
     * @param worker the worker that runs the save
     * @param snapshots collects the items to save; invoked on the worker
     * @param playerOf the player an item belongs to, used for logging
     * @param save writes one item; a thrown exception counts as that player's failure
     * @param logFailure logs one player's failure
     * @param aggregateMessage message of the aggregated exception, thrown only if some item failed
     * @throws IllegalStateException if at least one item failed; every failure is a suppressed exception
     */
    public static <T> void onWorker(
            DatabaseWorker worker,
            Supplier<List<T>> snapshots,
            Function<T, UUID> playerOf,
            Consumer<T> save,
            BiConsumer<UUID, Exception> logFailure,
            String aggregateMessage
    ) {
        worker.call(() -> {
            List<Exception> failures = new ArrayList<>();
            for (T snapshot : snapshots.get()) {
                try {
                    save.accept(snapshot);
                } catch (Exception failure) {
                    logFailure.accept(playerOf.apply(snapshot), failure);
                    failures.add(failure);
                }
            }
            if (!failures.isEmpty()) {
                IllegalStateException aggregate = new IllegalStateException(aggregateMessage);
                failures.forEach(aggregate::addSuppressed);
                throw aggregate;
            }
            return null;
        });
    }
}
