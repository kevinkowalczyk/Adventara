package io.github.kevinkowalczyk.adventara.bukkit.gui;

import java.util.Objects;

/** One visible click hint, e.g. "Left-click · Open details". */
public record MenuHint(ClickKind click, String label) {

    public MenuHint {
        Objects.requireNonNull(click, "click");
        Objects.requireNonNull(label, "label");
    }
}
