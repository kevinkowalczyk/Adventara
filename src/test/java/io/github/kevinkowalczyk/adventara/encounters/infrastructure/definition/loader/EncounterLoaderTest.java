package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.loader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EncounterLoaderTest {
    @TempDir
    Path dataFolder;

    @Nested
    class LoadAll {

        @Test
        void loadsBothExtensionsInRequestedOrderWithoutValidation() throws IOException {
            // Arrange
            write("first.yml", "id: first");
            write("second.yaml", "id: second");
            var loader = loader();

            // Act
            var configs = loader.loadAll(List.of("second.yaml", "first.yml"));

            // Assert
            assertThat(configs).extracting(EncounterConfig::getId).containsExactly("second", "first");
            assertThat(configs.getFirst().getSpawn()).isNull();
        }

        @Test
        void skipsMalformedYamlAndNonYamlNames() throws IOException {
            // Arrange
            write("broken.yml", "id: [broken");
            write("valid.yml", "id: valid");
            var loader = loader();

            // Act
            var configs = loader.loadAll(List.of("notes.txt", "broken.yml", "valid.yml"));

            // Assert
            assertThat(configs).extracting(EncounterConfig::getId).containsExactly("valid");
        }

        @Test
        void propagatesMissingFileErrors() {
            // Arrange
            var loader = loader();

            // Act
            Throwable thrown = catchThrowable(() -> loader.loadAll(List.of("missing.yml")));

            // Assert
            assertThat(thrown).isInstanceOf(IOException.class);
        }

        @Test
        void returnsNoConfigsForAMissingFolder() throws IOException {
            // Arrange
            var loader = loader();

            // Act
            var configs = loader.loadAll(List.of());

            // Assert
            assertThat(configs).isEmpty();
        }

        @Test
        void leavesOutEmptyFiles() throws IOException {
            // Arrange
            write("empty.yml", "");
            write("valid.yml", "id: valid");
            var loader = loader();

            // Act
            var configs = loader.loadAll(List.of("empty.yml", "valid.yml"));

            // Assert
            assertThat(configs).extracting(EncounterConfig::getId).containsExactly("valid");
        }
    }

    private EncounterLoaderYamlImpl loader() {
        return new EncounterLoaderYamlImpl(new EncounterParserYamlImpl(), dataFolder);
    }

    private void write(String name, String contents) throws IOException {
        Path folder = Files.createDirectories(dataFolder.resolve("encounters"));
        Files.writeString(folder.resolve(name), contents);
    }
}
