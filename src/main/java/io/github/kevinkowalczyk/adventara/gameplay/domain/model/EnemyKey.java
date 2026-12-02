package io.github.kevinkowalczyk.adventara.gameplay.domain.model;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Identifies an entity source, not the quest target it may represent.
 *
 * @param namespacedKey canonical lowercase namespace and path, such as {@code minecraft:zombie}
 */
public record EnemyKey(String namespacedKey) {

    private static final Pattern FORMAT = Pattern.compile("[a-z0-9._-]+:[a-z0-9/._-]+");

    public EnemyKey {
        Objects.requireNonNull(namespacedKey, "namespacedKey");
        if (!FORMAT.matcher(namespacedKey).matches()) {
            throw new IllegalArgumentException("Invalid enemy key: " + namespacedKey);
        }
    }

    /**
     * Creates a vanilla enemy key without silently normalizing the supplied path.
     *
     * @param path lowercase Minecraft entity path without a namespace
     * @return a validated Minecraft enemy key
     * @throws NullPointerException if the path is null
     * @throws IllegalArgumentException if the resulting key is invalid
     */
    public static EnemyKey minecraft(String path) {
        return new EnemyKey("minecraft:" + Objects.requireNonNull(path, "path"));
    }
}
