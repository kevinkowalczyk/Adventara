package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.parser.DialogueParser;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionDirectory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Loads YAML files from the plugin's {@code dialogues} directory. */
@Component
public class DialogueLoaderYamlImpl implements DialogueLoader {

    private final DialogueParser parser;
    private final YamlDefinitionDirectory directory;

    public DialogueLoaderYamlImpl(DialogueParser parser, Path dataFolderPath) {
        this.parser = parser;
        this.directory = new YamlDefinitionDirectory(dataFolderPath.resolve("dialogues"), "dialogue");
    }

    @Override
    public List<DialogueConfig> loadAll(List<String> resourceNames) throws IOException {
        return directory.loadAll(resourceNames, parser::parse);
    }
}
