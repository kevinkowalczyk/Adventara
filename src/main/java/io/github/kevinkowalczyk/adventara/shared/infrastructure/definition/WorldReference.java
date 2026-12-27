package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import java.util.Objects;
import java.util.Optional;

/**
 * A single reference to a Minecraft world inside a definition file.
 *
 * @param file  definition file name relative to the plugin data folder
 * @param id    optional definition ID when the file contains individual named definitions
 * @param path  field path within the file or definition
 * @param world configured world name
 */
public record WorldReference(String file, Optional<String> id, String path, String world) {

    public WorldReference {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(world, "world");
    }

    /** Creates a reference whose path already identifies the entry within the file. */
    public static WorldReference inFile(String file, String path, String world) {
        return new WorldReference(file, Optional.empty(), path, world);
    }

    /** Creates a reference scoped to a specific definition ID within the file. */
    public static WorldReference inDefinition(String file, String id, String path, String world) {
        return new WorldReference(file, Optional.of(id), path, world);
    }
}
