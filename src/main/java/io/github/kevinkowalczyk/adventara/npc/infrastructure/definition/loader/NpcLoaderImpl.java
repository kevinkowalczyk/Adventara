package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.exception.NpcException;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.mapper.NpcDefinitionMapper;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser.NpcParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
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
        Path file = dataFolderPath.resolve(FILE_NAME);
        try (InputStream is = Files.newInputStream(file)) {
            return mapper.map(FILE_NAME, parser.parse(is));
        } catch (IOException | RuntimeException e) {
            if (e instanceof NpcException npcException) {
                throw npcException;
            }
            throw new NpcException("Could not load " + FILE_NAME, e);
        }
    }
}
