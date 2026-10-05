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
        ItemStack item = label(
                entry.completed() ? Material.EMERALD : Material.GRAY_DYE, definition.getTitle());
        var meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.displayName(text(definition.getTitle(), rankColor(definition.getRank())));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(text(definition.getDescription(), NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(text("Category: " + definition.getCategory(), NamedTextColor.GRAY));
        lore.add(text(
                "Rank: " + readable(definition.getRank().name()), rankColor(definition.getRank())));
        lore.add(Component.empty());
        lore.add(text("Progress: " + entry.displayProgress() + " / "
                        + definition.getRequirement().requiredProgress(),
                NamedTextColor.WHITE));
        int completedSegments = (int) Math.round(entry.progressRatio() * PROGRESS_BAR_SEGMENTS);
        lore.add(text("■".repeat(completedSegments), NamedTextColor.GREEN)
                .append(text("■".repeat(PROGRESS_BAR_SEGMENTS - completedSegments),
                        NamedTextColor.DARK_GRAY)));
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

    public ItemStack label(Material material, String title, String... description) {
        ItemStack item = new ItemStack(material);
        var meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(text(title, NamedTextColor.WHITE));
            meta.lore(Arrays.stream(description)
                    .map(line -> text(line, NamedTextColor.GRAY))
                    .toList());
            item.setItemMeta(meta);
        }
        return item;
    }

    private static Component text(String value, NamedTextColor color) {
        return Component.text(value, color).decoration(TextDecoration.ITALIC, false);
    }

    private static String readable(String value) {
        String lower = value.toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private static NamedTextColor rankColor(AchievementRank rank) {
        return switch (rank) {
            case BEGINNER -> NamedTextColor.GRAY;
            case BRONZE -> NamedTextColor.GOLD;
            case SILVER -> NamedTextColor.WHITE;
            case GOLD -> NamedTextColor.YELLOW;
            case DIAMOND -> NamedTextColor.AQUA;
        };
    }
}
