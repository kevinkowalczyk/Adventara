package de.htwsaar.stl.questplugin.config;

import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import de.htwsaar.stl.questplugin.npc.loader.NpcLoader;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Configuration
public class NpcDefinitionConfig {

    @Bean
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public List<NpcDefinition> getDefinitions(Path dataFolderPath, JavaPlugin plugin, NpcLoader loader) {
        Path npcPath = dataFolderPath.resolve("npcs.yml");

        if (!Files.exists(npcPath)) {
            plugin.saveResource("npcs.yml", false);
        }

        return loader.loadAllNpcs();
    }
}