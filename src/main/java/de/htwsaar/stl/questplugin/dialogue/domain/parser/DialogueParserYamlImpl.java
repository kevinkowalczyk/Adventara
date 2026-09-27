package de.htwsaar.stl.questplugin.dialogue.domain.parser;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueConfig;
import de.htwsaar.stl.questplugin.dialogue.domain.exception.DialogueParseException;
import de.htwsaar.stl.questplugin.quest.definition.config.QuestConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.InputStream;

@Slf4j
@Component
@RequiredArgsConstructor
public class DialogueParserYamlImpl implements DialogueParser {

    private final Yaml yaml = new Yaml(
            new Constructor(QuestConfig.class, new LoaderOptions())
    );

    @Override
    public DialogueConfig parse(InputStream is) {
        try {
            return yaml.loadAs(is, DialogueConfig.class);
        } catch (YAMLException e) {
            log.error("Error while parsing DialogueConfig. Please check for syntax errors.", e);
            throw new DialogueParseException("Could not parse Dialogue", e);
        }
    }

}
