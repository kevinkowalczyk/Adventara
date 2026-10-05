package de.htwsaar.stl.adventara.achievement.bukkit;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.achievement.domain.model.presentation.AchievementEntry;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Service;

@Service
public class AchievementFactory {
    private static final int PROGRESS_BAR_SEGMENTS = 10;
    private static final DateTimeFormatter UNLOCK_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    public ItemStack createAchievementItem(AchievementEntry entry) {
        var definition = entry.achievement();
        ItemStack item = label(rankIcon(definition.rank()), definition.title());
        var meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.displayName(text(definition.title(), rankColor(definition.rank())));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(text(definition.description(), NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(text("Category: " + definition.category(), NamedTextColor.GRAY));
        lore.add(text(
                "Rank: " + readable(definition.rank().name()), rankColor(definition.rank())));
        lore.add(Component.empty());
        lore.add(text("Progress: " + entry.displayProgress() + " / "
                        + definition.requirement().requiredProgress(),
                NamedTextColor.WHITE));
        int completedSegments = (int) Math.round(entry.progressRatio() * PROGRESS_BAR_SEGMENTS);
        lore.add(text("■".repeat(completedSegments), NamedTextColor.GREEN)
                .append(text("■".repeat(PROGRESS_BAR_SEGMENTS - completedSegments),
                        NamedTextColor.DARK_GRAY))
                .append(text("  " + (int) Math.round(entry.progressRatio() * 100) + "%",
                        NamedTextColor.WHITE)));
        lore.add(Component.empty());
        lore.add(switch (entry.status()) {
            case UNLOCKED -> text("✔ Unlocked", NamedTextColor.GREEN);
            case BLOCKED -> text(
                    "◇ Complete prerequisite achievements first", NamedTextColor.YELLOW);
            case LOCKED -> text("○ In progress", NamedTextColor.GRAY);
        });
        if (entry.unlockedAt() != null) {
            lore.add(text(UNLOCK_TIME.format(entry.unlockedAt()), NamedTextColor.DARK_GRAY));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Creates a filter showing all options, its current selection and both click directions.
     *
     * @param material icon used for this filter
     * @param title filter name shown before the selected option
     * @param options labels in the order used when cycling through the filter
     * @param selectedIndex index of the active option in the nonempty option list
     * @return filter item with highlighted selection and navigation hints
     */
    public ItemStack createFilterItem(Material material, String title,
            List<String> options, int selectedIndex) {
        ItemStack item = label(material, title + ": " + options.get(selectedIndex));
        var meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        for (int index = 0; index < options.size(); index++) {
            boolean selected = index == selectedIndex;
            lore.add(text((selected ? "✔ " : "• ") + options.get(index),
                    selected ? NamedTextColor.GREEN : NamedTextColor.GRAY));
        }
        lore.add(Component.empty());
        lore.add(text("Forward: ", NamedTextColor.GRAY)
                .append(text("Left click", NamedTextColor.YELLOW)));
        lore.add(text("Backward: ", NamedTextColor.GRAY)
                .append(text("Right click", NamedTextColor.YELLOW)));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack label(Material material, String title, String... description) {
        ItemStack item = new ItemStack(material);
        var meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(text(title, NamedTextColor.GOLD));
            meta.lore(Arrays.stream(description)
                    .map(line -> text(line, NamedTextColor.GRAY))
                    .toList());
            item.setItemMeta(meta);
        }
        return item;
    }

    private static Component text(String value, TextColor color) {
        return Component.text(value, color).decoration(TextDecoration.ITALIC, false);
    }

    private static String readable(String value) {
        String lower = value.toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private static Material rankIcon(AchievementRank rank) {
        return switch (rank) {
            case BEGINNER -> Material.GRAY_DYE;
            case BRONZE -> Material.BROWN_DYE;
            case SILVER -> Material.WHITE_DYE;
            case GOLD -> Material.ORANGE_DYE;
            case DIAMOND -> Material.CYAN_DYE;
        };
    }

    private static TextColor rankColor(AchievementRank rank) {
        return switch (rank) {
            case BEGINNER -> NamedTextColor.GRAY;
            case BRONZE -> TextColor.color(0xCD7F32);
            case SILVER -> NamedTextColor.WHITE;
            case GOLD -> NamedTextColor.GOLD;
            case DIAMOND -> NamedTextColor.AQUA;
        };
    }
}
