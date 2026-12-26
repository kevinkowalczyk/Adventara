package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionParser;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
public class YamlQuestParserImpl implements QuestParser {

    private final YamlDefinitionParser<QuestConfig> yaml =
            new YamlDefinitionParser<>(QuestConfig.class, "quest");

    @Override
    public QuestConfig parse(InputStream inputStream) {
        return yaml.parse(inputStream).orElse(null);
    }
}
