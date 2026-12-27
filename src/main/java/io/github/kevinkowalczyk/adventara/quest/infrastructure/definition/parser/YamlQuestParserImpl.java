package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionParser;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.regex.Pattern;

@Component
public class YamlQuestParserImpl implements QuestParser {

    private final YamlDefinitionParser<QuestConfig> yaml =
            new YamlDefinitionParser<>(QuestConfig.class, "quest");

    /** Top-level keys that only the old quest format had; every old quest needed {@code questType}. */
    private static final Pattern OLD_FORMAT = Pattern.compile("(?m)^(method|questType|quest-type|requirements)\\s*:");

    @Override
    public QuestConfig parse(InputStream inputStream) {
        return yaml.parse(inputStream, OLD_FORMAT, "uses the old quest format; "
                + "convert it as described in the migration section of docs/quests/definition.md").orElse(null);
    }
}
