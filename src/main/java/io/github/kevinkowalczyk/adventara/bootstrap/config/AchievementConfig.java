package io.github.kevinkowalczyk.adventara.bootstrap.config;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader.AchievementLoader;
import java.nio.file.Path;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AchievementConfig {

    @Bean
    public Map<String, Achievement> achievements(
            Path dataFolderPath, DefaultDefinitionConfig defaultDefinitionConfig, AchievementLoader loader) {
        defaultDefinitionConfig.saveDefaultAchievements(dataFolderPath);
        return loader.loadAllAchievements();
    }
}
