package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.exception.EncounterParseException;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EncounterLoaderYamlImpl implements EncounterLoader {
    private final EncounterParser parser;
    @Qualifier("dataFolderPath")
    private final Path dataFolderPath;

    @Override
    public List<EncounterConfig> loadAll(List<String> resourceNames) throws IOException {
        List<EncounterConfig> encounters = new ArrayList<>();
        for (String resourceName : resourceNames) {
            if (!resourceName.endsWith(".yml") && !resourceName.endsWith(".yaml")) {
                continue;
            }
            Path file = dataFolderPath.resolve("encounters").resolve(resourceName);
            try (InputStream inputStream = Files.newInputStream(file)) {
                encounters.add(parser.parse(inputStream));
            } catch (EncounterParseException exception) {
                log.error("Failed to parse encounter from {}", resourceName, exception);
            }
        }
        return encounters;
    }
}
