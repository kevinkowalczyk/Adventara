package io.github.kevinkowalczyk.adventara.bukkit.gui.style;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/** Concrete colors of the shared menu palette. */
public final class MenuTheme {

    public static final TextColor GOLD = TextColor.color(0xFFC845);
    public static final TextColor AQUA = TextColor.color(0x55D6E0);
    public static final TextColor WHITE = NamedTextColor.WHITE;
    public static final TextColor GRAY = TextColor.color(0x7A7A7A);
    public static final TextColor GREEN = TextColor.color(0x6BD66B);
    public static final TextColor SECONDARY = TextColor.color(0xA0A0A0);
    public static final TextColor HEADING = TextColor.color(0xE8B04A);
    public static final TextColor KEY = NamedTextColor.YELLOW;
    public static final TextColor RED = TextColor.color(0xE05555);

    private MenuTheme() {
    }

    public static TextColor color(MenuColor token) {
        return switch (token) {
            case READY -> GOLD;
            case ACTIVE -> AQUA;
            case AVAILABLE, TEXT -> WHITE;
            case LOCKED, HINT -> GRAY;
            case DONE -> GREEN;
            case SECONDARY -> SECONDARY;
            case HEADING -> HEADING;
            case KEY -> KEY;
            case ERROR -> RED;
        };
    }

    public static TextColor color(StatusStyle style) {
        return color(style.color());
    }
}
