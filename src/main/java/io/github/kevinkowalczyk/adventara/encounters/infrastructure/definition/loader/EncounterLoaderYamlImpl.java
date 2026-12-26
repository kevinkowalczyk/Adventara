package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParser;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionDirectory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Loads YAML files from the plugin's {@code encounters} directory. */
@Component
public class EncounterLoaderYamlImpl implements EncounterLoader {

    private final EncounterParser parser;
    private final YamlDefinitionDirectory directory;

    public EncounterLoaderYamlImpl(EncounterParser parser, Path dataFolderPath) {
        this.parser = parser;
        this.directory = new YamlDefinitionDirectory(dataFolderPath.resolve("encounters"), "encounter");
    }

    @Override
    public List<EncounterConfig> loadAll(List<String> resourceNames) throws IOException {
        return directory.loadAll(resourceNames, parser::parse);
    }
}
