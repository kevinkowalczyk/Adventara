package de.htwsaar.stl.adventara.achievement.bukkit;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementService;
import de.htwsaar.stl.adventara.achievement.infrastructure.menu.AchievementMenuCoordinator;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import org.bukkit.Bukkit;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
public class AchievementGui {
    private final AchievementFactory factory;
    private final AchievementService achievements;
    private final AchievementRegistry registry;
    private final AchievementMenuCoordinator<AchievementMenu> menus;

    public AchievementGui(AchievementFactory factory, AchievementService achievements,
                          AchievementRegistry registry, PlatformTaskScheduler scheduler) {
        this.factory = factory;
        this.achievements = achievements;
        this.registry = registry;
        this.menus = new AchievementMenuCoordinator<>(scheduler);
    }

    public void open(UUID player) {
        menus.open(player, () -> {
            if (Bukkit.getPlayer(player) == null) return null;
            AchievementMenu menu = new AchievementMenu(player);
            int slot = 10;
            for (String id : registry.getIds()) {
                if (slot >= menu.getInventory().getSize()) break;
                var definition = registry.getAchievement(id).orElseThrow();
                menu.getInventory().setItem(slot++, factory.createAchievementItem(new AchievementView(
                        player, id, definition, achievements.getProgress(player, id),
                        achievements.getPlayerAchievement(player, id).isPresent())));
            }
            return menu;
        }, menu -> {
            var online = Bukkit.getPlayer(player);
            if (online != null) online.openInventory(menu.getInventory());
        });
    }

    public void close(UUID player, AchievementMenu menu) { menus.close(player, menu); }
}
