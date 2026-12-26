package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config.NpcFileConfig;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.exception.NpcException;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.mapper.NpcDefinitionMapper;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser.NpcParser;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionFile;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NpcLoaderImpl implements NpcLoader {
    private static final String FILE_NAME = "npcs.yml";

    private final Path dataFolderPath;
    private final NpcParser parser;
    private final NpcDefinitionMapper mapper;

    @Override
    public List<NpcDefinition> loadAllNpcs() {
        try {
            return new YamlDefinitionFile(dataFolderPath.resolve(FILE_NAME), "NPC")
                    .load(parser::parse, NpcLoaderImpl::isEmpty)
                    .map(config -> mapper.map(FILE_NAME, config))
                    .orElseGet(List::of);
        } catch (IOException | RuntimeException e) {
            if (e instanceof NpcException npcException) {
                throw npcException;
            }
            throw new NpcException("Could not load " + FILE_NAME, e);
        }
    }

    private static boolean isEmpty(NpcFileConfig config) {
        return config.getNpcs() == null || config.getNpcs().isEmpty();
    }
}
