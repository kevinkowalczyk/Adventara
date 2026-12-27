package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionParser;
import java.io.InputStream;
import org.springframework.stereotype.Component;

@Component
public class AreaParser {

    private final YamlDefinitionParser<AreaFileConfig> yaml =
            new YamlDefinitionParser<>(AreaFileConfig.class, "areas.yml");

    /** @return the raw file; an empty file yields a config without areas */
    public AreaFileConfig parse(InputStream inputStream) {
        return yaml.parse(inputStream).orElseGet(AreaFileConfig::new);
    }
}
