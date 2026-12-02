package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.exception.DialogueParseException;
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

    private final Yaml yaml = createYaml();

    private static Yaml createYaml() {
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        return new Yaml(new Constructor(DialogueConfig.class, options));
    }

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
