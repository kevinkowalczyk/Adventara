package de.htwsaar.stl.adventara.bootstrap.config;

import de.htwsaar.stl.adventara.achievement.application.port.AchievementDefinitionSource;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementEvaluator;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.loader.AchievementLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AchievementConfig {

    @Bean
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public Map<String, Achievement> achievements(Path dataFolderPath, JavaPlugin plugin, AchievementLoader loader) {
        Path achievementsFile =
                dataFolderPath.resolve("achievements.yml");

        if (!Files.exists(achievementsFile)) {
            plugin.saveResource("achievements.yml", false);
        }

        return loader.loadAllAchievements();
    }

    @Bean
    public AchievementEvaluator achievementEvaluator(AchievementDefinitionSource definitions) {
        return new AchievementEvaluator(definitions);
    }
}
