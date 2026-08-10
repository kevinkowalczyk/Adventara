package de.htwsaar.stl.questplugin.config;

import com.google.common.eventbus.EventBus;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.plugin.java.JavaPlugin;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Stream;

@Configuration
public class AppConfig {

    @Bean
    public DataSource dataSource(Path dataFolderPath) throws IOException {
        Files.createDirectories(dataFolderPath);
        Path dbPath = dataFolderPath.resolve("quests.sqlite");

        SQLiteConfig config = new SQLiteConfig();
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);
        config.setPragma(SQLiteConfig.Pragma.SYNCHRONOUS, "NORMAL");
        config.setBusyTimeout(5000);

        SQLiteDataSource ds = new SQLiteDataSource(config);
        ds.setUrl("jdbc:sqlite:" + dbPath.toAbsolutePath());

        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setDataSource(ds);

        hikariConfig.setMaximumPoolSize(3);
        hikariConfig.setMinimumIdle(1);
        hikariConfig.setPoolName("quest-sqlite-pool");

        return new HikariDataSource(hikariConfig);
    }

    @Bean
    public Logger logger() {
        return Logger.getLogger("QuestPlugin");
    }

    @Bean
    public Flyway flyway(DataSource dataSource) {
        return Flyway.configure()
                .dataSource(dataSource)
                .load();
    }

    @Bean
    public DSLContext dslContext(DataSource dataSource) {
        return DSL.using(dataSource, SQLDialect.SQLITE);
    }

    @Bean
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public Path dataFolderPath(JavaPlugin plugin) {
        return plugin.getDataFolder().toPath();
    }

    @Bean
    public List<String> questResourceNames(Path dataFolderPath) throws IOException {
        Path questsDir  = dataFolderPath.resolve("quests");

        if (!Files.exists(questsDir)) {
            Files.createDirectories(questsDir);
            return List.of();
        }

        try (Stream<Path> files = Files.list(questsDir)) {
            return files
                    .filter(p -> !Files.isDirectory(p))
                    .map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(".yml") || name.endsWith(".yaml"))
                    .toList();
        }
    }

    @Bean
    public EventBus eventBus() {
        return new EventBus();
    }
}