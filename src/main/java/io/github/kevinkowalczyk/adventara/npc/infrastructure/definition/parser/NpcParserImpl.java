package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config.NpcFileConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionParser;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
public class NpcParserImpl implements NpcParser {

    private final YamlDefinitionParser<NpcFileConfig> yaml =
            new YamlDefinitionParser<>(NpcFileConfig.class, "npcs.yml");

    @Override
    public NpcFileConfig parse(InputStream inputStream) {
        return yaml.parse(inputStream).orElseGet(NpcFileConfig::new);
    }
}
