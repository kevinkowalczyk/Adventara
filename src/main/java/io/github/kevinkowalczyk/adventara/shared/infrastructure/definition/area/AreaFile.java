package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area;

import java.nio.file.Path;
import java.util.Objects;

/** Location of the operator's {@code areas.yml}; a dedicated type keeps it apart from other paths. */
public record AreaFile(Path path) {

    public AreaFile {
        Objects.requireNonNull(path, "path");
    }
}
