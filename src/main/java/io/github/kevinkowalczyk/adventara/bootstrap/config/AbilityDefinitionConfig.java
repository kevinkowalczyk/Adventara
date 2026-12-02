package io.github.kevinkowalczyk.adventara.bootstrap.config;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.definition.AbilityConfigLoader;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Configuration
public class AbilityDefinitionConfig {

    @Bean
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public List<AbilityDefinition> abilityDefinitions(JavaPlugin plugin, AbilityConfigLoader loader) throws IOException {
        File configFile = new File(plugin.getDataFolder(), "abilities.yml");

        if (!configFile.exists()) {
            plugin.saveResource("abilities.yml", false);
        }

        try (InputStream input = new FileInputStream(configFile)) {
            return loader.load(input);
        }
    }
}