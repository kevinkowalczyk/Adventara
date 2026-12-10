package io.github.kevinkowalczyk.adventara.achievement.bukkit;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementOverview;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementOverviewQuery;
import io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.AchievementMenu;
import io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.AchievementMenuCoordinator;
import io.github.kevinkowalczyk.adventara.achievement.domain.events.AchievementProgressChangedEvent;
import io.github.kevinkowalczyk.adventara.achievement.domain.events.AchievementUnlockedEvent;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.time.ZoneId;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Obtains display snapshots and coordinates menu lifetime in each player's scheduler. */
@Slf4j
@Component
public class AchievementMenuController {

    private final DomainEventSubscriptions eventSubscriptions;
    private static final Duration LOADING_REFRESH_INTERVAL = Duration.ofMillis(250);

    private final MenuNavigator navigator;
    private final AchievementOverviewQuery achievements;
    private final AchievementMenuCoordinator<AchievementMenu> menus;

    public AchievementMenuController(
            MenuNavigator navigator,
            AchievementOverviewQuery achievements,
            PlatformTaskScheduler scheduler,
            DomainEventSubscriptions eventSubscriptions
    ) {
        this.eventSubscriptions = eventSubscriptions;
        this.navigator = navigator;
        this.achievements = achievements;
        menus = new AchievementMenuCoordinator<>(scheduler);
    }

    public void open(UUID playerId) {
        menus.open(playerId, () -> createMenu(playerId), menu -> {
            update(menu);
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                menu.open(player);
            }
        });
    }

    private AchievementMenu createMenu(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        return player == null ? null
                : new AchievementMenu(player, navigator, this, ZoneId.systemDefault());
    }

    private void update(AchievementMenu menu) {
        try {
            AchievementOverview overview = achievements.overview(menu.player());
            menu.update(overview);
            if (!overview.ready() && !overview.failed()) {
                menus.refreshAfter(menu.player(), menu, LOADING_REFRESH_INTERVAL, this::update);
            }
        } catch (RuntimeException exception) {
            log.error("Could not update achievements for {}", menu.player(), exception);
            menu.renderUnavailable();
        }
    }

    public void close(UUID playerId, AchievementMenu menu) {
        menus.close(playerId, menu);
    }

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void left(PlayerLeftEvent event) {
        menus.current(event.getPlayer()).ifPresent(menu -> close(event.getPlayer(), menu));
    }

    @Subscribe
    public void changed(AchievementProgressChangedEvent event) {
        refresh(event.player());
    }

    @Subscribe
    public void unlocked(AchievementUnlockedEvent event) {
        refresh(event.player());
    }

    private void refresh(UUID playerId) {
        menus.current(playerId).ifPresent(menu -> menus.refresh(playerId, menu, this::update));
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
