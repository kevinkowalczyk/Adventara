package de.htwsaar.stl.adventara.bootstrap.config;

import de.htwsaar.stl.adventara.skills.domain.ability.definition.AbilityDefinition;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.definition.AbilityConfigLoader;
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