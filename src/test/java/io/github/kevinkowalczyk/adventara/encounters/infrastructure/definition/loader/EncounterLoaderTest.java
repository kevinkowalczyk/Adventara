package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.loader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParser;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class EncounterLoaderTest {
    @TempDir
    Path dataFolder;

    @Test
    void loadAll_ShouldLoadBothExtensionsInRequestedOrderWithoutValidation() throws IOException {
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
    void loadAll_ShouldSkipMalformedYamlAndNonYamlNames() throws IOException {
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
    void loadAll_ShouldPropagateMissingFileErrors() {
        // Arrange
        var loader = loader();

        // Act
        Throwable thrown = catchThrowable(() -> loader.loadAll(List.of("missing.yml")));

        // Assert
        assertThat(thrown).isInstanceOf(IOException.class);
    }

    @Test
    void loadAll_ShouldReturnNoConfigsForNoFileNames() throws IOException {
        // Arrange
        var loader = loader();

        // Act
        var configs = loader.loadAll(List.of());

        // Assert
        assertThat(configs).isEmpty();
    }

    @Test
    void loadAll_ShouldRetainEmptyDocumentsForSubsequentValidation() throws IOException {
        // Arrange
        write("empty.yml", "");
        var loader = loader();

        // Act
        var configs = loader.loadAll(List.of("empty.yml"));

        // Assert
        assertThat(configs).containsExactly((EncounterConfig) null);
    }

    @Test
    void loadAll_ShouldUseQualifiedDataFolderWhenSeveralPathsExist() throws IOException {
        // Arrange
        write("valid.yml", "id: valid");
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean("dataFolderPath", Path.class, () -> dataFolder);
            context.registerBean("otherPath", Path.class, () -> dataFolder.resolve("other"));
            context.registerBean(EncounterParser.class, EncounterParserYamlImpl::new);
            context.register(EncounterLoaderYamlImpl.class);
            context.refresh();
            var loader = context.getBean(EncounterLoaderYamlImpl.class);

            // Act
            var configs = loader.loadAll(List.of("valid.yml"));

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
