package io.github.kevinkowalczyk.adventara.shared.domain.model;

import java.util.Locale;

public record ItemKey(String namespacedKey) {

    private static final String NAMESPACE = "minecraft";

    public ItemKey {
        if (namespacedKey == null || namespacedKey.isBlank()) {
            throw new IllegalArgumentException("Item key must not be blank");
        }
    }

    public static ItemKey parse(final String value) {
        String normalized = value.trim().toLowerCase(Locale.ROOT);

        if (normalized.contains(":")) {
            throw new IllegalArgumentException(
                    "Item key must not contain a namespace " + value
            );
        }

        return new ItemKey(NAMESPACE + ":" + normalized);
    }
}
