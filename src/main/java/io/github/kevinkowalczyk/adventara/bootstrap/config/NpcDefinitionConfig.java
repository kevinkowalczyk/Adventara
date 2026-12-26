package io.github.kevinkowalczyk.adventara.bootstrap.config;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.loader.NpcLoader;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Configuration
public class NpcDefinitionConfig {

    @Bean
    public List<NpcDefinition> getNpcs(
            Path dataFolderPath, DefaultDefinitionConfig defaultDefinitionConfig, NpcLoader loader) throws IOException {
        defaultDefinitionConfig.saveDefaultNpcs(dataFolderPath);
        if (defaultDefinitionConfig.ignoresBundledFile(dataFolderPath, DefaultDefinitionConfig.NPC_FILE)) {
            return List.of();
        }
        return loader.loadAllNpcs();
    }
}
