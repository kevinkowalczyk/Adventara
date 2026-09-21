package de.htwsaar.stl.questplugin.quest.definition.loader;

import de.htwsaar.stl.questplugin.quest.definition.exception.QuestParseException;
import de.htwsaar.stl.questplugin.quest.definition.parser.QuestParser;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@Slf4j
@Component
@RequiredArgsConstructor
public class YamlQuestLoaderImpl implements QuestLoader {

    private final QuestParser parser;
    private final Path questDirectory;

    public List<Quest> loadAll(final Path directory) throws IOException {
        List<Quest> quests = new ArrayList<>();

        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.toList()) {
                if (!file.toString().endsWith(".yml")) {
                    continue;
                } try (InputStream is = Files.newInputStream(file)) {
                    quests.add(parser.parse(is));
                }
            }
        }

        return quests;
    }

    @Override
    public List<Quest> loadAll(List<String> resourceNames) throws IOException {
        List<Quest> quests = new ArrayList<>();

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