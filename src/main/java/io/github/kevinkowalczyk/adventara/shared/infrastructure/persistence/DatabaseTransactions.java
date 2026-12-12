package io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence;

import java.util.Objects;
import org.jooq.DSLContext;
import org.springframework.stereotype.Component;

/**
 * Runs writes that must commit or roll back together. Use it when several statements must all succeed or none
 * may. A single statement does not need it: it commits on its own.
 * <p>
 * The transaction is bound to the thread that starts it. Every DAO call inside the work must therefore run on that
 * same thread, which is the database thread of {@link DatabaseWorker}. A call from another thread would run outside
 * the transaction and commit on its own. So this class refuses to start a transaction on any other thread.
 * <p>
 * If the work throws, everything it wrote is rolled back and the exception is rethrown unchanged. A transaction
 * started inside another one is a savepoint: if it fails, only its own writes are rolled back, and the failure is
 * still rethrown to the caller.
 */
@Component
public final class DatabaseTransactions {

    private final DSLContext dsl;
    private final DatabaseWorker worker;

    public DatabaseTransactions(DSLContext dsl, DatabaseWorker worker) {
        this.dsl = Objects.requireNonNull(dsl, "dsl");
        this.worker = Objects.requireNonNull(worker, "worker");
    }

    /**
     * Runs the work in one transaction and commits it when the work returns.
     *
     * @param work the writes to run on the database thread, through the context of this class
     * @throws IllegalStateException if called from a thread other than the database thread
     * @throws RuntimeException the failure of the work, after it was rolled back
     */
    public void inTransaction(Runnable work) {
        Objects.requireNonNull(work, "work");
        requireDatabaseThread();
        dsl.transaction(() -> work.run());
    }

    private void requireDatabaseThread() {
        if (!worker.isWorkerThread()) {
            throw new IllegalStateException(
                    "A transaction must run on the database thread, through DatabaseWorker");
        }
    }
}
