package io.github.kevinkowalczyk.adventara.bootstrap.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DslContexts;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.SqliteDataSources;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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

        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setDataSource(SqliteDataSources.forFile(dbPath));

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
