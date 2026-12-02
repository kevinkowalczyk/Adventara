package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.loader;

import java.nio.file.Path;
import java.util.Objects;

/** Location of the operator's {@code rewards.yml}; a dedicated type keeps it apart from other paths. */
public record RewardsFile(Path path) {

    public RewardsFile {
        Objects.requireNonNull(path, "path");
    }
}
