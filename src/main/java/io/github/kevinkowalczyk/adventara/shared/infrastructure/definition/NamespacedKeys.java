package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

/**
 * The {@code minecraft:} namespace is optional in definition files. Every reader goes through this class, so
 * {@code stone} and {@code minecraft:stone} are the same everywhere.
 */
public final class NamespacedKeys {

    private static final String DEFAULT_NAMESPACE = "minecraft:";

    private NamespacedKeys() {
    }

    /**
     * @return the key with its namespace, adding {@code minecraft:} if it has none. Missing and blank values
     *         and tags written with {@code #} stay as they are, so the validation reports them.
     */
    public static String qualified(String key) {
        if (key == null || key.isBlank() || key.startsWith("#") || key.contains(":")) {
            return key;
        }
        return DEFAULT_NAMESPACE + key;
    }

    /** @return the key without the {@code minecraft:} namespace; other namespaces stay */
    public static String unqualified(String key) {
        return key != null && key.startsWith(DEFAULT_NAMESPACE) ? key.substring(DEFAULT_NAMESPACE.length()) : key;
    }
}
