package de.htwsaar.stl.adventara.bukkit.gui.lore;

import de.htwsaar.stl.adventara.bukkit.gui.style.MenuColor;
import java.util.Objects;

/** A run of equally styled text within one tooltip line. */
public record LoreSegment(String text, MenuColor color, boolean bold) {

    public LoreSegment {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(color, "color");
    }

    public static LoreSegment of(String text, MenuColor color) {
        return new LoreSegment(text, color, false);
    }
}
