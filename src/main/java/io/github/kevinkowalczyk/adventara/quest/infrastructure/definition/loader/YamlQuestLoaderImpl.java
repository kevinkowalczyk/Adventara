package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.exception.QuestParseException;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.QuestParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class YamlQuestLoaderImpl implements QuestLoader {

    private final QuestParser parser;
    private final Path questDirectory;

    @Override
    public List<QuestConfig> loadAll(List<String> resourceNames) throws IOException {
        List<QuestConfig> quests = new ArrayList<>();

        for (String resourceName : resourceNames) {
            if (!resourceName.endsWith(".yml") && !resourceName.endsWith(".yaml")) {
                continue;
            }

            Path file = questDirectory.resolve("quests").resolve(resourceName);
            try (InputStream is = Files.newInputStream(file)) {
                quests.add(parser.parse(is));
            } catch (QuestParseException e) {
                log.error(
                        "Failed to parse quest from {}",
                        resourceName,
                        e
                );
            }
        }
        return quests;
    }
}
