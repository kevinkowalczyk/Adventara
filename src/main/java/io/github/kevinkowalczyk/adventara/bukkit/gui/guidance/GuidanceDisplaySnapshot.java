package io.github.kevinkowalczyk.adventara.bukkit.gui.guidance;

import java.util.Objects;

/** Small, platform-independent sidebar line describing the active guidance display. */
public record GuidanceDisplaySnapshot(String sidebarLine) {
    public GuidanceDisplaySnapshot {
        Objects.requireNonNull(sidebarLine, "sidebarLine");
    }
}
