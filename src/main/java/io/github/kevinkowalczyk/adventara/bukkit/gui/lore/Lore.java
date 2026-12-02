package io.github.kevinkowalczyk.adventara.bukkit.gui.lore;

import java.util.List;

/** Platform-free tooltip text, rendered to components by {@link LoreRenderer}. */
public record Lore(List<LoreLine> lines) {

    public Lore {
        lines = List.copyOf(lines);
    }

    public static Lore empty() {
        return new Lore(List.of());
    }

    /** @return the unstyled lines, mainly for tests */
    public List<String> plainLines() {
        return lines.stream().map(LoreLine::plainText).toList();
    }
}
