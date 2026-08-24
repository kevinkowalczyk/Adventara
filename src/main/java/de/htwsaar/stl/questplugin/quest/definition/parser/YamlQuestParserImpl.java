package de.htwsaar.stl.questplugin.quest.definition.parser;

import de.htwsaar.stl.questplugin.quest.definition.exception.QuestParseException;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.InputStream;

@Slf4j
@Component
@Primary
@RequiredArgsConstructor
public class YamlQuestParserImpl implements QuestParser {

    private final Yaml yaml = new Yaml(
            new Constructor(Quest.class, new LoaderOptions())
    );

    @Override
    public Quest parse(final InputStream inputStream) throws QuestParseException {
        if (inputStream == null) {
            log.error(
                    "Quest couldn't be parsed: input stream was null."
            );
            throw new QuestParseException("Quest not found");
        }

        try {
            return yaml.loadAs(inputStream, Quest.class);
        } catch (YAMLException e) {
            log.error(
                    "Quest couldn't be parsed: invalid YAML syntax. ",
                    e
            );
            throw new QuestParseException("Invalid quest YAML syntax", e);
        }
    }
}
