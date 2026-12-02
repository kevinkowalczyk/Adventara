package io.github.kevinkowalczyk.adventara.bukkit.gui.style;

/**
 * The shared status palette: the same meaning always uses the same color and symbol. Features map
 * their own status enums onto these styles, so the menu kit stays independent of every feature.
 */
public enum StatusStyle {
    READY("★", MenuColor.READY),
    ACTIVE("➜", MenuColor.ACTIVE),
    AVAILABLE("✦", MenuColor.AVAILABLE),
    LOCKED("◇", MenuColor.LOCKED),
    DONE("✔", MenuColor.DONE);

    private final String symbol;
    private final MenuColor color;

    StatusStyle(String symbol, MenuColor color) {
        this.symbol = symbol;
        this.color = color;
    }

    public String symbol() {
        return symbol;
    }

    public MenuColor color() {
        return color;
    }
}
