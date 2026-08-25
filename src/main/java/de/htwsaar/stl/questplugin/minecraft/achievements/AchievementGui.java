package de.htwsaar.stl.questplugin.minecraft.achievements;

import de.htwsaar.stl.questplugin.achievement.model.Achievement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementRank;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;
import de.htwsaar.stl.questplugin.achievement.registry.AchievementRegistry;
import de.htwsaar.stl.questplugin.achievement.service.AchievementService;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class AchievementGui implements InventoryHolder {

    private static final int SIZE = 27;

    private static final Component TITLE =
            Component.text(
                    "Achievements",
                    NamedTextColor.DARK_GRAY
            );

    private final AchievementService achievementService;
    private final AchievementRegistry achievementRegistry;

    private Inventory inventory;

    public void open(Player player) {

        inventory = Bukkit.createInventory(
                this,
                SIZE,
                TITLE
        );

        AchievementType[] achievementTypes =
                AchievementType.values();

        for (int i = 0; i < achievementTypes.length && i < SIZE; i++) {

            AchievementType achievementType =
                    achievementTypes[i];

            Achievement achievement = achievementRegistry
                    .getAchievement(achievementType)
                    .orElse(null);

            if (achievement == null) {
                continue;
            }

            int progress = achievementService.getProgress(
                    player.getUniqueId(),
                    achievementType
            );

            inventory.setItem(
                    i + 10,
                    createAchievementItem(
                            player,
                            achievementType,
                            achievement,
                            progress
                    )
            );
        }

        player.openInventory(inventory);
    }

    private ItemStack createAchievementItem(
            Player player,
            AchievementType achievementType,
            Achievement achievement,
            int progress
    ) {

        boolean unlocked = achievementService
                .getAchievement(
                        player.getUniqueId(),
                        achievementType
                )
                .isPresent();

        Material material = unlocked
                ? Material.EMERALD
                : Material.GRAY_DYE;

        ItemStack item = new ItemStack(material);

        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        meta.displayName(
                Component.text(
                        achievement.getTitle(),
                        getRankColor(achievement.getRank())
                ).decoration(
                        TextDecoration.ITALIC,
                        false
                )
        );

        List<Component> lore = new ArrayList<>();

        lore.add(Component.empty());

        lore.add(
                Component.text(
                        achievement.getDescription(),
                        NamedTextColor.GRAY
                ).decoration(
                        TextDecoration.ITALIC,
                        false
                )
        );

        lore.add(Component.empty());

        lore.add(
                Component.text(
                        "Rank: ",
                        NamedTextColor.GRAY
                ).decoration(
                        TextDecoration.ITALIC,
                        false
                ).append(
                        Component.text(
                                achievement.getRank().name(),
                                getRankColor(achievement.getRank())
                        ).decoration(
                                TextDecoration.ITALIC,
                                false
                        )
                )
        );

        lore.add(Component.empty());

        int required =
                achievement.getRequirement().getAmount();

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

        lore.add(Component.empty());

        if (unlocked) {

            lore.add(
                    Component.text(
                            "✔ Unlocked",
                            NamedTextColor.GREEN
                    ).decoration(
                            TextDecoration.ITALIC,
                            false
                    )
            );

        } else {

            lore.add(
                    Component.text(
                            "✘ Locked",
                            NamedTextColor.RED
                    ).decoration(
                            TextDecoration.ITALIC,
                            false
                    )
            );
        }

        meta.lore(lore);

        item.setItemMeta(meta);

        return item;
    }

    private Component createProgressBar(
            int progress,
            int required
    ) {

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

    private NamedTextColor getRankColor(
            AchievementRank rank
    ) {

        return switch (rank) {
            case BEGINNER -> NamedTextColor.GRAY;
            case BRONZE -> NamedTextColor.GOLD;
            case SILVER -> NamedTextColor.WHITE;
            case GOLD -> NamedTextColor.YELLOW;
            case DIAMOND -> NamedTextColor.AQUA;
        };
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}