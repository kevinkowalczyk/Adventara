package io.github.kevinkowalczyk.adventara.gameplay.domain.model;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Identifies a block source without retaining a platform material or block instance.
 *
 * @param namespacedKey canonical lowercase namespace and path, such as {@code minecraft:oak_log}
 */
public record BlockKey(String namespacedKey) {

    private static final Pattern FORMAT = Pattern.compile("[a-z0-9._-]+:[a-z0-9/._-]+");

    public BlockKey {
        Objects.requireNonNull(namespacedKey, "namespacedKey");
        if (!FORMAT.matcher(namespacedKey).matches()) {
            throw new IllegalArgumentException("Invalid block key: " + namespacedKey);
        }
    }

    /**
     * Creates a vanilla block key without silently normalizing the supplied path.
     *
     * @param path lowercase Minecraft block path without a namespace
     * @return a validated Minecraft block key
     * @throws NullPointerException if the path is null
     * @throws IllegalArgumentException if the resulting key is invalid
     */
    public static BlockKey minecraft(String path) {
        return new BlockKey("minecraft:" + Objects.requireNonNull(path, "path"));
    }
}
