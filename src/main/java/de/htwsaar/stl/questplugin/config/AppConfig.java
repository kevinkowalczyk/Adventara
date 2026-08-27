package de.htwsaar.stl.questplugin.config;

import com.google.common.eventbus.EventBus;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Stream;

@Configuration
public class AppConfig {

    @Bean
    public Logger logger() {
        return Logger.getLogger("QuestPlugin");
    }

    @Bean
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public Path dataFolderPath(JavaPlugin plugin) throws IOException {

        Path dataFolderPath = plugin.getDataFolder().toPath();

        Files.createDirectories(dataFolderPath);

        Path achievementsFile =
                dataFolderPath.resolve("achievements.yml");

        if (!Files.exists(achievementsFile)) {
            plugin.saveResource("achievements.yml", false);
        }

        return dataFolderPath;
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