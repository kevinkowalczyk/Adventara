package de.htwsaar.stl.adventara.dialogue.domain;

import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.loader.DialogueLoader;
import de.htwsaar.stl.adventara.dialogue.infrastructure.loader.DialogueLoaderYamlImpl;
import de.htwsaar.stl.adventara.dialogue.infrastructure.parser.DialogueParserYamlImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class DialogueLoaderTest {

    @TempDir
    Path dataFolder;

    @Test
    void loadAll_ShouldLoadYmlAndYamlFilesInRequestedOrder() throws IOException {
        // Arrange
        writeDialogue("miner.yml", "miner");
        writeDialogue("farmer.yaml", "farmer");
        DialogueLoader loader = loader();

        // Act
        List<DialogueConfig> dialogues = loader.loadAll(List.of("farmer.yaml", "miner.yml"));

        // Assert
        assertThat(dialogues)
                .as("both YAML extensions should load in the supplied order")
                .extracting(DialogueConfig::getId)
                .containsExactly("farmer", "miner");
    }

    @Test
    void loadAll_ShouldIgnoreNonYamlNames() throws IOException {
        // Arrange
        writeDialogue("miner.yml", "miner");
        DialogueLoader loader = loader();

        // Act
        List<DialogueConfig> dialogues = loader.loadAll(List.of("notes.txt", "miner.yml"));

        // Assert
        assertThat(dialogues)
                .as("non-YAML names should be ignored without opening a file")
                .extracting(DialogueConfig::getId)
                .containsExactly("miner");
    }

    @Test
    void loadAll_ShouldSkipMalformedDialogueAndContinue() throws IOException {
        // Arrange
        writeFile("broken.yml", "id: [invalid");
        writeDialogue("miner.yml", "miner");
        DialogueLoader loader = loader();

        // Act
        List<DialogueConfig> dialogues = loader.loadAll(List.of("broken.yml", "miner.yml"));

        // Assert
        assertThat(dialogues)
                .as("a parse error should not prevent later dialogues from loading")
                .extracting(DialogueConfig::getId)
                .containsExactly("miner");
    }

    @Test
    void loadAll_ShouldPropagateIoFailureForMissingYamlFile() {
        // Arrange
        DialogueLoader loader = loader();

        // Act
        Throwable thrown = catchThrowable(() -> loader.loadAll(List.of("missing.yml")));

        // Assert
        assertThat(thrown)
                .as("missing YAML files should surface an I/O failure")
                .isInstanceOf(IOException.class);
    }

    @Test
    void loadAll_ShouldReturnEmptyListForNoNames() throws IOException {
        // Arrange
        DialogueLoader loader = loader();

        // Act
        List<DialogueConfig> dialogues = loader.loadAll(List.of());

        // Assert
        assertThat(dialogues)
                .as("an empty file list should load no dialogues")
                .isEmpty();
    }

    private DialogueLoader loader() {
        return new DialogueLoaderYamlImpl(new DialogueParserYamlImpl(), dataFolder);
    }

    private void writeDialogue(String fileName, String dialogueId) throws IOException {
        writeFile(fileName, """
                id: %s
                start: greeting
                nodes:
                  greeting:
                    text: "Hello."
                    choices: []
                """.formatted(dialogueId));
    }

    private void writeFile(String fileName, String contents) throws IOException {
        Path dialogueFolder = Files.createDirectories(dataFolder.resolve("dialogues"));
        Files.writeString(dialogueFolder.resolve(fileName), contents);
    }


}
