package de.htwsaar.stl.questplugin.minecraft.achievements;

import de.htwsaar.stl.questplugin.achievement.model.AchievementRank;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

@org.springframework.stereotype.Component
public class AchievementFactory {

    public ItemStack createAchievementItem(AchievementView view) {

        Material material = view.completed()
                ? Material.EMERALD
                : Material.GRAY_DYE;

        ItemStack item = new ItemStack(material);

        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        meta.displayName(
                Component.text(
                        view.achievement().getTitle(),
                        getRankColor(view.achievement().getRank())
                ).decoration(
                        TextDecoration.ITALIC,
                        false
                )
        );

        List<Component> description = new ArrayList<>();

        description.add(Component.empty());

        description.add(createDescription(view));

        description.add(Component.empty());

        description.add(createRank(view));

        description.add(Component.empty());

        description.addAll(createProgressBar(view));

        description.add(Component.empty());

        description.add(createStatus(view));

        meta.lore(description);

        item.setItemMeta(meta);
        return item;
    }

    private Component createDescription(AchievementView view) {
        String description = view.achievement().getDescription();
        return Component.text(
                description,
                NamedTextColor.GRAY
        ).decoration(
                TextDecoration.ITALIC,
                false
        );
    }

    private Component createRank(AchievementView view) {
        AchievementRank rank = view.achievement().getRank();

        return Component.text(
                "Rank: ",
                NamedTextColor.GRAY
        ).decoration(
                TextDecoration.ITALIC,
                false
        ).append(
                Component.text(
                        rank.name(),
                        getRankColor(rank)
                ).decoration(
                        TextDecoration.ITALIC,
                        false
                )
        );
    }

    private List<Component> createProgressBar(AchievementView view) {
        List<Component> lore = new ArrayList<>();

        int required =
                view.achievement().getRequirement().getAmount();

        int progress = view.progress();

        int displayProgress =
                Math.min(progress, required);

        lore.add(
                Component.text(
                        "Progress: ",
                        NamedTextColor.GRAY
                ).decoration(
                        TextDecoration.ITALIC,
                        false
                ).append(
                        Component.text(
                                displayProgress,
                                NamedTextColor.WHITE
                        ).decoration(
                                TextDecoration.ITALIC,
                                false
                        )
                ).append(
                        Component.text(
                                " / ",
                                NamedTextColor.DARK_GRAY
                        ).decoration(
                                TextDecoration.ITALIC,
                                false
                        )
                ).append(
                        Component.text(
                                required,
                                NamedTextColor.WHITE
                        ).decoration(
                                TextDecoration.ITALIC,
                                false
                        )
                )
        );

        lore.add(
                createProgressBar(
                        progress,
                        required
                )
        );
        return lore;
    }

    private Component createStatus(AchievementView view) {
        boolean completed = view.completed();

        if (completed) {

            return Component.text(
                    "✔ Unlocked",
                    NamedTextColor.GREEN
            ).decoration(
                    TextDecoration.ITALIC,
                    false
            );

        } else {

            return Component.text(
                    "✘ Locked",
                    NamedTextColor.RED
            ).decoration(
                    TextDecoration.ITALIC,
                    false
            );
        }
    }

    private Component createProgressBar(int progress, int required) {

        int length = 10;

        double percentage = required <= 0
                ? 1.0
                : Math.min(
                1.0,
                (double) progress / required
        );

        int completed =
                (int) Math.round(
                        percentage * length
                );

        return Component.text(
                        "■".repeat(completed),
                        NamedTextColor.GREEN
                )
                .append(
                        Component.text(
                                "■".repeat(
                                        length - completed
                                ),
                                NamedTextColor.DARK_GRAY
                        )
                )
                .decoration(
                        TextDecoration.ITALIC,
                        false
                );
    }

    private NamedTextColor getRankColor(AchievementRank rank) {

        return switch (rank) {
            case BEGINNER -> NamedTextColor.GRAY;
            case BRONZE -> NamedTextColor.GOLD;
            case SILVER -> NamedTextColor.WHITE;
            case GOLD -> NamedTextColor.YELLOW;
            case DIAMOND -> NamedTextColor.AQUA;
        };
    }
}