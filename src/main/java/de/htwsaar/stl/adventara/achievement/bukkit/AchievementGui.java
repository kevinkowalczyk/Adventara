package de.htwsaar.stl.adventara.achievement.bukkit;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementType;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementService;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class AchievementGui implements InventoryHolder {

    private static final int SIZE = 27;

    private static final Component TITLE =
            Component.text(
                    "Achievements",
                    NamedTextColor.DARK_GRAY
            );

    private final AchievementFactory achievementFactory;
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

            boolean completed = achievementService.checkRequirementsForAchievement(
                    player.getUniqueId(), achievementType
            );

            AchievementView view = new AchievementView(
                    player.getUniqueId(),
                    achievementType,
                    achievement,
                    progress,
                    completed
            );

            inventory.setItem(
                    i + 10,
                    achievementFactory.createAchievementItem(view)
            );
        }

        player.openInventory(inventory);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}