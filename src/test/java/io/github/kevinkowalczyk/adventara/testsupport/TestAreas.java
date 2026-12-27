package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaCatalog;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaFile;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaLoaderYamlImpl;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaParser;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaValidator;
import java.nio.file.Path;

/** The area catalogue of {@code src/test/resources/areas.yml}, loaded with the production classes. */
public final class TestAreas {

    private TestAreas() {
    }

    public static AreaCatalog catalog() {
        return catalog(Path.of("src/test/resources/areas.yml"));
    }

    public static AreaCatalog catalog(Path file) {
        return new AreaCatalog(new AreaLoaderYamlImpl(new AreaParser(), new AreaFile(file)), new AreaValidator());
    }
}
