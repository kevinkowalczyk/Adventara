package io.github.kevinkowalczyk.adventara.bukkit.gui.style;

/**
 * Platform-free color tokens shared by every menu. {@link MenuTheme} maps them to concrete colors,
 * so models and their tests never depend on Adventure or Bukkit.
 */
public enum MenuColor {
    /** Ready to claim or currently in focus (gold). */
    READY,
    /** Active or in progress (aqua). */
    ACTIVE,
    /** Available to start (white). */
    AVAILABLE,
    /** Locked or disabled (gray). */
    LOCKED,
    /** Completed (green). */
    DONE,
    /** Primary body text. */
    TEXT,
    /** Secondary text such as descriptions. */
    SECONDARY,
    /** Section headings inside a tooltip. */
    HEADING,
    /** Click hints at the end of a tooltip. */
    HINT,
    /** The key or mouse button inside a click hint. */
    KEY,
    /** Failed requirements and error feedback. */
    ERROR
}
