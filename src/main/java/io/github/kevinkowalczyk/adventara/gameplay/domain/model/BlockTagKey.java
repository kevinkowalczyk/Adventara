package io.github.kevinkowalczyk.adventara.gameplay.domain.model;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Identifies a block tag without retaining platform registry objects.
 *
 * @param namespacedKey canonical lowercase namespace and path, such as {@code minecraft:logs}
 */
public record BlockTagKey(String namespacedKey) {

    private static final Pattern FORMAT = Pattern.compile("[a-z0-9._-]+:[a-z0-9/._-]+");

    public BlockTagKey {
        Objects.requireNonNull(namespacedKey, "namespacedKey");
        if (!FORMAT.matcher(namespacedKey).matches()) {
            throw new IllegalArgumentException("Invalid block tag key: " + namespacedKey);
        }
    }

    /**
     * Creates a vanilla block tag key without silently normalizing the supplied path.
     *
     * @param path lowercase Minecraft block tag path without a namespace
     * @return a validated Minecraft block tag key
     * @throws NullPointerException if the path is null
     * @throws IllegalArgumentException if the resulting key is invalid
     */
    public static BlockTagKey minecraft(String path) {
        return new BlockTagKey("minecraft:" + Objects.requireNonNull(path, "path"));
    }
}
