package de.htwsaar.stl.questplugin.quest.definition.parser;

import de.htwsaar.stl.questplugin.quest.definition.exception.QuestParseException;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.InputStream;
import java.util.logging.Logger;

@Component
@Primary
@RequiredArgsConstructor
public class YamlQuestParserImpl implements QuestParser {

    private final Logger logger;

    @Override
    public Quest parse(final InputStream inputStream) throws QuestParseException {
        Yaml yaml = new Yaml();

        if (inputStream == null) {
            logger.severe("Quest couldn't be parsed: input stream was null.");
            throw new QuestParseException("Quest not found");
        }

        try {
            return yaml.loadAs(inputStream, Quest.class);
        } catch (YAMLException e) {
            logger.severe("Quest couldn't be parsed: invalid YAML syntax. " + e.getMessage());
            throw new QuestParseException("Invalid quest YAML syntax", e);
        }
    }
}
