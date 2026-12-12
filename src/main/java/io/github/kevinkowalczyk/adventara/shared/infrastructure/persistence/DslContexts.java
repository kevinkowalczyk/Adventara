package io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence;

import java.util.Objects;
import javax.sql.DataSource;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.jooq.impl.DataSourceConnectionProvider;
import org.jooq.impl.DefaultConfiguration;
import org.jooq.impl.ThreadLocalTransactionProvider;

/**
 * Creates the jOOQ context of the SQLite database. Every production and test database goes through here, so
 * they all use the same transaction setup.
 * <p>
 * Transactions are bound to the calling thread: {@code dsl.transaction(() -> ...)} hands the transaction's
 * connection to every statement that the same thread runs inside it, and to no other thread. Statements outside
 * a transaction still take a connection from the pool and commit on their own. Use
 * {@link DatabaseTransactions} rather than calling {@code transaction} directly, so the thread rule is checked.
 * <p>
 * The connection provider is not set on the configuration: a {@link ThreadLocalTransactionProvider} must
 * supply it, and jOOQ rejects a separate one.
 */
public final class DslContexts {

    private DslContexts() {
    }

    /**
     * @param dataSource the pooled SQLite database
     * @return a context for SQLite with thread-bound transactions and nested transactions as savepoints
     */
    public static DSLContext create(DataSource dataSource) {
        Objects.requireNonNull(dataSource, "dataSource");
        return DSL.using(new DefaultConfiguration()
                .set(SQLDialect.SQLITE)
                .set(new ThreadLocalTransactionProvider(new DataSourceConnectionProvider(dataSource))));
    }
}
