package de.htwsaar.stl.adventara.bootstrap.config;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementType;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.loader.AchievementLoader;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@Configuration
public class AchievementConfig {

    @Bean
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public Map<AchievementType, Achievement> achievements(Path dataFolderPath, JavaPlugin plugin, AchievementLoader loader) {
        Path achievementsFile =
                dataFolderPath.resolve("achievements.yml");

        if (!Files.exists(achievementsFile)) {
            plugin.saveResource("achievements.yml", false);
        }

        return loader.loadAllAchievements();
    }
}