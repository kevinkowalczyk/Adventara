package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionParser;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.regex.Pattern;

@Component
public class EncounterParserYamlImpl implements EncounterParser {

    private final YamlDefinitionParser<EncounterConfig> yaml =
            new YamlDefinitionParser<>(EncounterConfig.class, "encounter");

    /** A spawn with its own world or center, which the old format had instead of an area. */
    private static final Pattern OLD_FORMAT =
            Pattern.compile("(?m)^\\s+(world|center)\\s*:|\\{[^}]*\\b(world|center)\\s*:");

    @Override
    public EncounterConfig parse(InputStream inputStream) {
        return yaml.parse(inputStream, OLD_FORMAT, "uses the old encounter format, spawn now "
                + "names an area of areas.yml; convert it as described in the migration section of "
                + "docs/quests/definition.md").orElse(null);
    }
}
