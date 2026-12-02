package io.github.kevinkowalczyk.adventara.bukkit.gui.lore;

import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuTheme;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextDecoration;

/** Turns platform-free lore into Adventure components without the default italic style. */
public final class LoreRenderer {

    private LoreRenderer() {
    }

    public static List<Component> render(Lore lore) {
        return lore.lines().stream().map(LoreRenderer::render).toList();
    }

    public static Component render(LoreLine line) {
        TextComponent.Builder builder = Component.text().decoration(TextDecoration.ITALIC, false);
        line.segments().forEach(segment -> builder.append(render(segment)));
        return builder.build();
    }

    public static Component render(LoreSegment segment) {
        return Component.text(segment.text(), MenuTheme.color(segment.color()))
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, segment.bold());
    }

    /** Renders a single-colored title line, e.g. an item name. */
    public static Component title(String text, MenuColor color) {
        return render(LoreSegment.of(text, color));
    }
}
