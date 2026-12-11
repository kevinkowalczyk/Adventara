package io.github.kevinkowalczyk.adventara.testsupport;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DslContexts;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteConnection;
import org.sqlite.SQLiteDataSource;

/**
 * A fresh, fully migrated SQLite database for one test, without Spring.
 *
 * <p>Register it as an instance field so every test method gets its own database:
 *
 * <pre>{@code
 * @RegisterExtension
 * final TestDatabase database = TestDatabase.inMemory();
 * }</pre>
 *
 * The database is dropped when the test ends, so tests never share state and can run in parallel.
 * The Flyway migrations run once per JVM into a template; every database starts as a copy of it,
 * which takes well under a millisecond.
 */
public final class TestDatabase implements AfterEachCallback, AutoCloseable {

    private final AutoCloseable resource;
    private final DataSource dataSource;
    private final DSLContext dsl;

    private TestDatabase(AutoCloseable resource, DataSource dataSource) {
        this.resource = resource;
        this.dataSource = dataSource;
        this.dsl = DslContexts.create(dataSource);
    }

    /** A private in-memory database on a single connection: the default for DAO and integration tests. */
    public static TestDatabase inMemory() {
        try {
            Connection connection = openMigratedInMemory();
            return new TestDatabase(connection, new SingleConnectionDataSource(connection, true));
        } catch (SQLException exception) {
            throw new IllegalStateException("could not open an in-memory SQLite database", exception);
        }
    }

    /**
     * A database file in {@code directory} (use a {@code @TempDir}) behind a small connection pool in
     * WAL mode, like production. Only for tests that need several connections at once.
     */
    public static TestDatabase pooledFile(Path directory) {
        Path file = directory.resolve("adventara-test.sqlite").toAbsolutePath();
        try (Connection template = openMigratedInMemory(); Statement statement = template.createStatement()) {
            statement.executeUpdate("backup to '" + file + "'");
        } catch (SQLException exception) {
            throw new IllegalStateException("could not create the test database file", exception);
        }

        SQLiteConfig sqliteConfig = new SQLiteConfig();
        sqliteConfig.setJournalMode(SQLiteConfig.JournalMode.WAL);
        sqliteConfig.setPragma(SQLiteConfig.Pragma.SYNCHRONOUS, "NORMAL");
        sqliteConfig.setBusyTimeout(5_000);
        sqliteConfig.setPragma(SQLiteConfig.Pragma.FOREIGN_KEYS, "ON");
        SQLiteDataSource sqliteDataSource = new SQLiteDataSource(sqliteConfig);
        sqliteDataSource.setUrl("jdbc:sqlite:" + file);

        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setDataSource(sqliteDataSource);
        hikariConfig.setMaximumPoolSize(3);
        hikariConfig.setMinimumIdle(1);
        HikariDataSource pool = new HikariDataSource(hikariConfig);
        return new TestDatabase(pool, pool);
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
            resource.close();
        } catch (Exception exception) {
            throw new IllegalStateException("could not close the test database", exception);
        }
    }

    private static Connection openMigratedInMemory() throws SQLException {
        Connection connection = openInMemory();
        connection.unwrap(SQLiteConnection.class).deserialize("main", MigratedTemplate.BYTES.clone());
        return connection;
    }

    private static Connection openInMemory() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite::memory:?foreign_keys=on");
    }

    /** The migrated schema, built once on first use and never changed afterwards. */
    private static final class MigratedTemplate {

        private static final byte[] BYTES = migrate();

        private static byte[] migrate() {
            try (Connection connection = openInMemory()) {
                Flyway.configure()
                        .dataSource(new SingleConnectionDataSource(connection, true))
                        .locations("classpath:db/migration")
                        .load()
                        .migrate();
                return connection.unwrap(SQLiteConnection.class).serialize("main");
            } catch (SQLException exception) {
                throw new IllegalStateException("could not migrate the template database", exception);
            }
        }
    }
}
