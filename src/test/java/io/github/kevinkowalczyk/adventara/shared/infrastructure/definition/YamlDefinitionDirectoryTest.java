package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class YamlDefinitionDirectoryTest {

    @TempDir
    Path folder;

    @Test
    void readsYamlFilesInTheGivenOrderAndIgnoresOthers() throws IOException {
        // Arrange
        write("b.yaml", "second");
        write("a.yml", "first");
        write("notes.txt", "ignored");

        // Act
        List<String> contents = new YamlDefinitionDirectory(folder)
                .loadAll(List.of("notes.txt", "b.yaml", "a.yml"), YamlDefinitionDirectoryTest::read);

        // Assert
        assertThat(contents).containsExactly("second", "first");
    }

    @Test
    void skipsOnlyFilesThatCannotBeParsed() throws IOException {
        // Arrange
        write("a.yml", "broken");
        write("b.yml", "valid");

        // Act
        List<String> contents = new YamlDefinitionDirectory(folder).loadAll(List.of("a.yml", "b.yml"), input -> {
            String content = read(input);
            if (content.equals("broken")) {
                throw new DefinitionParseException("broken file");
            }
            return content;
        });

        // Assert
        assertThat(contents).containsExactly("valid");
    }

    @Test
    void reportsAMissingFileToTheCaller() {
        // Act
        Throwable thrown = catchThrowable(() -> new YamlDefinitionDirectory(folder)
                .loadAll(List.of("missing.yml"), YamlDefinitionDirectoryTest::read));

        // Assert
        assertThat(thrown).isInstanceOf(IOException.class);
    }

    private void write(String fileName, String content) throws IOException {
        Files.writeString(folder.resolve(fileName), content);
    }

    private static String read(InputStream input) {
        try {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
