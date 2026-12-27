package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.InvalidDefinitionException;
import io.github.kevinkowalczyk.adventara.testsupport.TestAreas;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AreaCatalogTest {

    @TempDir
    private Path dataFolder;

    @Test
    void isEmptyWithoutTheFile() {
        // Act
        AreaCatalog catalog = TestAreas.catalog(dataFolder.resolve("areas.yml"));

        // Assert
        assertThat(catalog.ids()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "# nothing yet", "areas:", "areas: {}"})
    void isEmptyForAFileWithoutAreas(String content) throws IOException {
        // Act
        AreaCatalog catalog = load(content);

        // Assert
        assertThat(catalog.ids()).isEmpty();
    }

    @Test
    void providesTheAreasById() throws IOException {
        // Act
        AreaCatalog catalog = load("""
                areas:
                  road: {name: North Road, world: world, center: {x: 145, z: -405}, radius: 48}
                """);

        // Assert
        assertThat(catalog.ids()).containsExactly("road");
        assertThat(catalog.get("road")).isEqualTo(new Area("world", 145, -405, 48, Optional.of("North Road")));
        assertThat(catchThrowable(() -> catalog.get("gate"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsInvalidAreasNamingTheFile() {
        // Act
        Throwable thrown = catchThrowable(() -> load("areas:\n  road: {world: world}"));

        // Assert
        assertThat(thrown).isInstanceOf(InvalidDefinitionException.class)
                .hasMessageContaining("Area validation failed")
                .hasMessageContaining("areas.yml: 'areas.road.center' is required")
                .hasMessageContaining("areas.yml: 'areas.road.radius' is required");
    }

    private AreaCatalog load(String content) throws IOException {
        Path file = Files.writeString(dataFolder.resolve("areas.yml"), content);
        return TestAreas.catalog(file);
    }
}
