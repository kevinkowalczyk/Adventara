package io.github.kevinkowalczyk.adventara.bootstrap.config;

import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.ExperienceCurve;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.definition.ExperienceCurveConfigLoader;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

@Configuration
public class ExperienceCurveBeanConfig {

    @Bean
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public ExperienceCurve experienceCurve(JavaPlugin plugin, ExperienceCurveConfigLoader loader) throws IOException {
        File configFile = new File(plugin.getDataFolder(), "xpcurve.yml");

        if (!configFile.exists()) {
            plugin.saveResource("xpcurve.yml", false);
        }

        try (InputStream input = new FileInputStream(configFile)) {
            return loader.load(input);
        }
    }
}