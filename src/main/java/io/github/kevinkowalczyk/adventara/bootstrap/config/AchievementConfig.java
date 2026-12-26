package io.github.kevinkowalczyk.adventara.bootstrap.config;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader.AchievementLoader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AchievementConfig {

    @Bean
    public Map<String, Achievement> achievements(
            Path dataFolderPath, DefaultDefinitionConfig defaultDefinitionConfig, AchievementLoader loader)
            throws IOException {
        defaultDefinitionConfig.saveDefaultAchievements(dataFolderPath);
        if (defaultDefinitionConfig.ignoresBundledFile(dataFolderPath, DefaultDefinitionConfig.ACHIEVEMENT_FILE)) {
            return Map.of();
        }
        return loader.loadAllAchievements();
    }
}
