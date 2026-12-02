package io.github.kevinkowalczyk.adventara.bootstrap.config;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.loader.NpcLoader;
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
    public List<NpcDefinition> getNpcs(Path dataFolderPath, JavaPlugin plugin, NpcLoader loader) {
        Path npcPath = dataFolderPath.resolve(DefaultDefinitionConfig.NPC_FILE);

        if (!Files.exists(npcPath)) {
            plugin.saveResource(DefaultDefinitionConfig.NPC_FILE, false);
        }

        return loader.loadAllNpcs();
    }
}