package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionParser;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
public class EncounterParserYamlImpl implements EncounterParser {

    private final YamlDefinitionParser<EncounterConfig> yaml =
            new YamlDefinitionParser<>(EncounterConfig.class, "encounter");

    @Override
    public EncounterConfig parse(InputStream inputStream) {
        return yaml.parse(inputStream).orElse(null);
    }
}
