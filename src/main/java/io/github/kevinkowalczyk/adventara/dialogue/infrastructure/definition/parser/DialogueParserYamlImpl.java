package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionParser;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
public class DialogueParserYamlImpl implements DialogueParser {

    private final YamlDefinitionParser<DialogueConfig> yaml =
            new YamlDefinitionParser<>(DialogueConfig.class, "dialogue");

    @Override
    public DialogueConfig parse(InputStream inputStream) {
        return yaml.parse(inputStream).orElse(null);
    }
}
