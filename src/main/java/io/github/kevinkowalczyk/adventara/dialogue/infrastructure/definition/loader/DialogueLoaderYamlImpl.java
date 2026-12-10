package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.exception.DialogueParseException;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.parser.DialogueParser;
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
public class DialogueLoaderYamlImpl implements DialogueLoader {

    private final DialogueParser dialogueParser;
    private final Path dialogueDirectory;

    @Override
    public List<DialogueConfig> loadAll(List<String> resourceNames) throws IOException {
        List<DialogueConfig> dialogueConfigs = new ArrayList<>();

        for (String resourceName : resourceNames) {
            if (!resourceName.endsWith(".yml") && !resourceName.endsWith(".yaml")) {
                continue;
            }

            Path file = dialogueDirectory.resolve("dialogues").resolve(resourceName);

            try (InputStream inputStream = Files.newInputStream(file)) {
                DialogueConfig config = dialogueParser.parse(inputStream);
                dialogueConfigs.add(config);
            } catch (DialogueParseException e) {
                log.error(
                        "Failed to parse dialogue from {}",
                        resourceName,
                        e
                );
            }
        }
        return dialogueConfigs;
    }
}
