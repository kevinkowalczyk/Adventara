package io.github.kevinkowalczyk.adventara.testsupport;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepositoryJooqImpl;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Configuration(proxyBeanMethods = false)
@Import(PlayerRepositoryJooqImpl.class)
public class ConcurrentDatabaseIntegrationTestConfig {

    @Bean
    public TestDatabaseFile testDatabaseFile() throws IOException {
        return new TestDatabaseFile(Files.createTempFile("quest-concurrency-test-", ".sqlite"));
    }

    @Bean
    public DataSource dataSource(TestDatabaseFile databaseFile) {
        SQLiteConfig sqliteConfig = new SQLiteConfig();
        sqliteConfig.setJournalMode(SQLiteConfig.JournalMode.WAL);
        sqliteConfig.setPragma(SQLiteConfig.Pragma.SYNCHRONOUS, "NORMAL");
        sqliteConfig.setBusyTimeout(5_000);
        sqliteConfig.setPragma(SQLiteConfig.Pragma.FOREIGN_KEYS, "ON");

        SQLiteDataSource sqliteDataSource = new SQLiteDataSource(sqliteConfig);
        sqliteDataSource.setUrl("jdbc:sqlite:" + databaseFile.path().toAbsolutePath());

        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setDataSource(sqliteDataSource);
        hikariConfig.setMaximumPoolSize(3);
        hikariConfig.setMinimumIdle(1);
        hikariConfig.setPoolName("quest-concurrency-test-pool");
        return new HikariDataSource(hikariConfig);
    }

    @Bean
    public Flyway flyway(DataSource dataSource) {
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load();
        flyway.migrate();
        return flyway;
    }

    @Bean
    public DSLContext dslContext(DataSource dataSource, Flyway flyway) {
        return DSL.using(dataSource, SQLDialect.SQLITE);
    }

    public record TestDatabaseFile(Path path) implements AutoCloseable {

        @Override
        public void close() throws IOException {
            Files.deleteIfExists(path);
            Files.deleteIfExists(Path.of(path + "-wal"));
            Files.deleteIfExists(Path.of(path + "-shm"));
        }
    }
}
