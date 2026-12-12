package io.github.kevinkowalczyk.adventara.bootstrap.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DslContexts;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Configuration
public class DatabaseConfig {

    @Bean
    public DataSource dataSource(Path dataFolderPath) throws IOException {
        Files.createDirectories(dataFolderPath);
        Path dbPath = dataFolderPath.resolve("adventara.sqlite");

        SQLiteConfig config = new SQLiteConfig();
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);
        config.setPragma(SQLiteConfig.Pragma.SYNCHRONOUS, "NORMAL");
        config.setPragma(SQLiteConfig.Pragma.FOREIGN_KEYS, "ON");
        config.setBusyTimeout(5000);

        SQLiteDataSource ds = new SQLiteDataSource(config);
        ds.setUrl("jdbc:sqlite:" + dbPath.toAbsolutePath());

        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setDataSource(ds);

        hikariConfig.setMaximumPoolSize(3);
        hikariConfig.setMinimumIdle(1);
        hikariConfig.setPoolName("adventara-sqlite-pool");

        return new HikariDataSource(hikariConfig);
    }

    @Bean
    public Flyway flyway(DataSource dataSource) {
        return Flyway.configure()
                .dataSource(dataSource)
                .load();
    }

    @Bean
    public DSLContext dslContext(DataSource dataSource) {
        return DslContexts.create(dataSource);
    }
}
