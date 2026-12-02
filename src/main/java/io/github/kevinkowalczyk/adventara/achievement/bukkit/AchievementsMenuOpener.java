package io.github.kevinkowalczyk.adventara.achievement.bukkit;

import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementEntry;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementOverview;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementOverviewQuery;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuOpener;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Plugs the achievement menu into the hub and the header tabs. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AchievementsMenuOpener implements MenuOpener {

    static final String UNLOCKED = " unlocked";
    static final String LOADING = "Loading…";

    private final AchievementMenuController controller;
    private final AchievementOverviewQuery achievements;

    @Override
    public MenuTarget target() {
        return MenuTarget.ACHIEVEMENTS;
    }

    @Override
    public void open(Player player) {
        controller.open(player.getUniqueId());
    }

    @Override
    public Lore summary(UUID player) {
        try {
            AchievementOverview overview = achievements.overview(player);
            if (!overview.ready()) {
                return new LoreBuilder().text(LOADING).build();
            }
            long unlocked = overview.entries().stream().filter(AchievementEntry::completed).count();
            return new LoreBuilder()
                    .text(unlocked + " / " + overview.entries().size() + UNLOCKED, MenuColor.DONE)
                    .build();
        } catch (RuntimeException exception) {
            log.warn("Could not summarize achievements for {}", player, exception);
            return Lore.empty();
        }
    }
}
