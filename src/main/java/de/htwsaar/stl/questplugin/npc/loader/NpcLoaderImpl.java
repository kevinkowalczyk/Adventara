package de.htwsaar.stl.questplugin.npc.loader;

import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import de.htwsaar.stl.questplugin.npc.parser.NpcParser;
import de.htwsaar.stl.questplugin.npc.exception.NpcException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Component
@RequiredArgsConstructor
public class NpcLoaderImpl implements NpcLoader {

    private final Path dataFolderPath;
    private final NpcParser parser;

    @Override
    public List<NpcDefinition> loadAllNpcs() {
        Path file = dataFolderPath.resolve("npcs.yml");

        try (InputStream is =
                     Files.newInputStream(file)) {

            return parser.parse(is);
        } catch (Exception e) {
            throw new NpcException("Could not load npcs.yml");
        }
    }
}