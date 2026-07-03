package de.htwsaar.stl.questplugin.quests.parser;

import de.htwsaar.stl.questplugin.quests.exception.QuestParseException;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;

@Component
@Primary
public class YamlQuestParserImpl implements QuestParser {

    @Override
    public Quest parse(final InputStream inputStream) throws QuestParseException {
        Yaml yaml = new Yaml();

        if (inputStream == null) {
            throw new QuestParseException("Quest not found");
        }

        // this throws an YAMLException if a quest cant be created from the inputStream,
        // usually because of wrong syntax in the .yml
        return yaml.loadAs(inputStream, Quest.class);
    }
}
