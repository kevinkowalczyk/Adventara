package io.github.kevinkowalczyk.adventara.bukkit.gui.lore;

import io.github.kevinkowalczyk.adventara.bukkit.gui.ClickKind;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuHint;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.apache.commons.text.WordUtils;

/**
 * Builds tooltips with a fixed width, consistent sections, progress bars and click hints.
 *
 * <p>Blank lines only separate content: leading, trailing and repeated blank lines are dropped, so
 * optional sections never leave gaps. Click hints are always listed last, ordered left, right,
 * shift, regardless of the order in which they were added.</p>
 */
public final class LoreBuilder {

    /** Maximum characters per wrapped tooltip line. */
    public static final int WIDTH = 32;

    static final int BAR_CELLS = 10;
    static final String FILLED_CELL = "▰";
    static final String EMPTY_CELL = "▱";
    private static final String HINT_MARKER = "▸ ";
    private static final String HINT_SEPARATOR = " · ";

    private final List<LoreLine> lines = new ArrayList<>();
    private final List<MenuHint> hints = new ArrayList<>();

    /** Adds a section heading. */
    public LoreBuilder heading(String text) {
        lines.add(LoreLine.of(new LoreSegment(text, MenuColor.HEADING, false)));
        return this;
    }

    /** Adds secondary text wrapped to {@link #WIDTH}; long words are broken. */
    public LoreBuilder text(String text) {
        return text(text, MenuColor.SECONDARY);
    }

    /** Adds text in the given color wrapped to {@link #WIDTH}; long words are broken. */
    public LoreBuilder text(String text, MenuColor color) {
        wrap(text).forEach(line -> lines.add(LoreLine.of(line, color)));
        return this;
    }

    /** Adds a single, unwrapped line made of styled segments. */
    public LoreBuilder line(LoreSegment... segments) {
        lines.add(LoreLine.of(segments));
        return this;
    }

    /** Adds all lines of prepared lore, e.g. a summary supplied by another component. */
    public LoreBuilder append(Lore lore) {
        lines.addAll(lore.lines());
        return this;
    }

    /** Adds a "key: value" line. */
    public LoreBuilder keyValue(String key, String value) {
        return line(LoreSegment.of(key + ": ", MenuColor.SECONDARY), LoreSegment.of(value, MenuColor.TEXT));
    }

    /** Adds a ten-cell progress bar followed by "current / required"; values are clamped. */
    public LoreBuilder progress(int current, int required) {
        lines.add(progressLine(current, required));
        return this;
    }

    /** Separates the next section from the previous one. */
    public LoreBuilder blank() {
        lines.add(LoreLine.empty());
        return this;
    }

    /** Adds a click hint, listed after all content. */
    public LoreBuilder hint(ClickKind click, String label) {
        hints.add(new MenuHint(click, label));
        return this;
    }

    /** Adds several click hints, listed after all content. */
    public LoreBuilder hints(Collection<MenuHint> menuHints) {
        hints.addAll(menuHints);
        return this;
    }

    public Lore build() {
        List<LoreLine> result = new ArrayList<>();
        for (LoreLine line : lines) {
            boolean separator = line.isEmpty();
            if (separator && (result.isEmpty() || result.getLast().isEmpty())) {
                continue;
            }
            result.add(separator ? LoreLine.empty() : line);
        }
        if (!hints.isEmpty()) {
            if (!result.isEmpty() && !result.getLast().isEmpty()) {
                result.add(LoreLine.empty());
            }
            hints.stream()
                    .sorted(Comparator.comparing(MenuHint::click))
                    .map(LoreBuilder::hintLine)
                    .forEach(result::add);
        }
        while (!result.isEmpty() && result.getLast().isEmpty()) {
            result.removeLast();
        }
        return new Lore(result);
    }

    /** Wraps text to {@link #WIDTH}, breaking words longer than a line. */
    public static List<String> wrap(String text) {
        Objects.requireNonNull(text, "text");
        if (text.isBlank()) {
            return List.of();
        }
        List<String> wrapped = new ArrayList<>();
        for (String paragraph : text.strip().split("\\R")) {
            if (paragraph.isBlank()) {
                continue;
            }
            for (String line : WordUtils.wrap(paragraph.strip(), WIDTH, "\n", true).split("\n")) {
                wrapped.add(line.strip());
            }
        }
        return List.copyOf(wrapped);
    }

    /** Creates the progress line used by {@link #progress(int, int)}. */
    public static LoreLine progressLine(int current, int required) {
        int safeRequired = Math.max(0, required);
        int shown = Math.clamp(current, 0, safeRequired);
        boolean complete = shown >= safeRequired;
        int filled = complete ? BAR_CELLS : (int) ((long) shown * BAR_CELLS / safeRequired);
        return LoreLine.of(
                LoreSegment.of(FILLED_CELL.repeat(filled), complete ? MenuColor.DONE : MenuColor.ACTIVE),
                LoreSegment.of(EMPTY_CELL.repeat(BAR_CELLS - filled), MenuColor.LOCKED),
                LoreSegment.of(" " + shown + " / " + safeRequired, MenuColor.TEXT));
    }

    private static LoreLine hintLine(MenuHint hint) {
        return LoreLine.of(
                LoreSegment.of(HINT_MARKER, MenuColor.HINT),
                LoreSegment.of(hint.click().label(), MenuColor.KEY),
                LoreSegment.of(HINT_SEPARATOR + hint.label(), MenuColor.HINT));
    }
}
