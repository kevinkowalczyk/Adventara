package io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence;

import java.nio.file.Path;
import java.util.Objects;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

/**
 * The SQLite settings of the plugin's database file. Production and tests that need a file both use them, so the
 * tests cannot drift from production.
 */
public final class SqliteDataSources {

    private SqliteDataSources() {
    }

    /**
     * @param file the database file, created on first use
     * @return an unpooled data source for the file
     */
    public static SQLiteDataSource forFile(Path file) {
        Objects.requireNonNull(file, "file");

        SQLiteConfig config = new SQLiteConfig();
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);
        config.setPragma(SQLiteConfig.Pragma.SYNCHRONOUS, "NORMAL");
        config.setPragma(SQLiteConfig.Pragma.FOREIGN_KEYS, "ON");
        config.setBusyTimeout(5000);
        // Two threads write to the file: the database worker and the block tracker. A deferred transaction that
        // has read and then writes after the other one committed fails at once with SQLITE_BUSY_SNAPSHOT, without
        // waiting. Taking the write lock at BEGIN makes the other writer wait there, under the busy timeout.
        config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);

        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + file.toAbsolutePath());
        return dataSource;
    }
}
