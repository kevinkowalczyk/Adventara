package io.github.kevinkowalczyk.adventara.bukkit.gui.lore;

import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import java.util.List;
import java.util.stream.Collectors;

/** One tooltip line; an empty line separates sections. */
public record LoreLine(List<LoreSegment> segments) {

    public LoreLine {
        segments = List.copyOf(segments);
    }

    public static LoreLine of(LoreSegment... segments) {
        return new LoreLine(List.of(segments));
    }

    public static LoreLine of(String text, MenuColor color) {
        return of(LoreSegment.of(text, color));
    }

    public static LoreLine empty() {
        return new LoreLine(List.of());
    }

    public boolean isEmpty() {
        return segments.stream().allMatch(segment -> segment.text().isEmpty());
    }

    /** @return the unstyled text, mainly for tests and logging */
    public String plainText() {
        return segments.stream().map(LoreSegment::text).collect(Collectors.joining());
    }
}
