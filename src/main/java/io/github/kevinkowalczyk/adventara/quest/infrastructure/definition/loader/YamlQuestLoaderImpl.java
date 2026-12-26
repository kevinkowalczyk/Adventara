package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.QuestParser;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionDirectory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Loads YAML files from the plugin's {@code quests} directory. */
@Component
public class YamlQuestLoaderImpl implements QuestLoader {

    private final QuestParser parser;
    private final YamlDefinitionDirectory directory;

    public YamlQuestLoaderImpl(QuestParser parser, Path dataFolderPath) {
        this.parser = parser;
        this.directory = new YamlDefinitionDirectory(dataFolderPath.resolve("quests"), "quest");
    }

    @Override
    public List<QuestConfig> loadAll(List<String> resourceNames) throws IOException {
        return directory.loadAll(resourceNames, parser::parse);
    }
}
