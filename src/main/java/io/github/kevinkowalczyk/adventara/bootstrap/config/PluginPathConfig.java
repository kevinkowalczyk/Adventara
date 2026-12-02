package io.github.kevinkowalczyk.adventara.bootstrap.config;

import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;

@Configuration
public class PluginPathConfig {

    @Bean
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public Path dataFolderPath(JavaPlugin plugin) {
        return plugin.getDataFolder().toPath();
    }

}