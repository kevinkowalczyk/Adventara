package io.github.kevinkowalczyk.adventara.testsupport;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

/**
 * A fresh, fully migrated in-memory SQLite database for one test, without Spring.
 *
 * <p>Register it as an instance field so every test method gets its own database:
 *
 * <pre>{@code
 * @RegisterExtension
 * final TestDatabase database = TestDatabase.inMemory();
 * }</pre>
 *
 * The database lives on a single connection and is dropped when the test ends, so tests never
 * share state and can run in parallel.
 */
public final class TestDatabase implements AfterEachCallback, AutoCloseable {

    private final Connection connection;
    private final SingleConnectionDataSource dataSource;
    private final DSLContext dsl;

    private TestDatabase(Connection connection) {
        this.connection = connection;
        this.dataSource = new SingleConnectionDataSource(connection, true);
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();
        this.dsl = DSL.using(dataSource, SQLDialect.SQLITE);
    }

    /** Opens a new private in-memory database and applies all Flyway migrations. */
    public static TestDatabase inMemory() {
        try {
            return new TestDatabase(DriverManager.getConnection("jdbc:sqlite::memory:?foreign_keys=on"));
        } catch (SQLException exception) {
            throw new IllegalStateException("could not open an in-memory SQLite database", exception);
        }
    }

    public DSLContext dsl() {
        return dsl;
    }

    public DataSource dataSource() {
        return dataSource;
    }

    /** Counts the rows of a table, for assertions on what a DAO wrote. */
    public int count(String table) {
        return dsl.fetchCount(DSL.table(DSL.name(table)));
    }

    @Override
    public void afterEach(ExtensionContext context) {
        close();
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException exception) {
            throw new IllegalStateException("could not close the test database", exception);
        }
    }
}
