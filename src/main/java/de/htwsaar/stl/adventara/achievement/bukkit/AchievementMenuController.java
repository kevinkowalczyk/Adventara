package de.htwsaar.stl.adventara.achievement.bukkit;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.achievement.domain.events.AchievementProgressChangedEvent;
import de.htwsaar.stl.adventara.achievement.domain.events.AchievementUnlockedEvent;
import de.htwsaar.stl.adventara.achievement.application.model.AchievementOverview;
import de.htwsaar.stl.adventara.achievement.application.port.inbound.AchievementOverviewQuery;
import de.htwsaar.stl.adventara.achievement.infrastructure.menu.AchievementMenuCoordinator;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Obtains display snapshots and coordinates menu lifetime in each player's scheduler. */
@Slf4j
@Component
public class AchievementMenuController {

    private final DomainEventSubscriptions eventSubscriptions;
    private static final Duration LOADING_REFRESH_INTERVAL = Duration.ofMillis(250);

    private final AchievementFactory itemFactory;
    private final AchievementOverviewQuery achievements;
    private final AchievementMenuCoordinator<AchievementGui> menus;

    public AchievementMenuController(
            AchievementFactory itemFactory,
            AchievementOverviewQuery achievements,
            PlatformTaskScheduler scheduler,
            DomainEventSubscriptions eventSubscriptions
    ) {
        this.eventSubscriptions = eventSubscriptions;
        this.itemFactory = itemFactory;
        this.achievements = achievements;
        menus = new AchievementMenuCoordinator<>(scheduler);
    }

    public void open(UUID playerId) {
        menus.open(playerId, () -> createMenu(playerId), menu -> {
            update(menu);
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                player.openInventory(menu.getInventory());
            }
        });
    }

    private AchievementGui createMenu(UUID playerId) {
        if (Bukkit.getPlayer(playerId) == null) {
            return null;
        }
        return new AchievementGui(playerId, itemFactory);
    }

    private void update(AchievementGui menu) {
        try {
            AchievementOverview overview = achievements.overview(menu.player());
            menu.render(overview);
            if (!overview.ready() && !overview.failed()) {
                menus.refreshAfter(menu.player(), menu, LOADING_REFRESH_INTERVAL, this::update);
            }
        } catch (RuntimeException exception) {
            log.error("Could not update achievements for {}", menu.player(), exception);
            menu.renderUnavailable();
        }
    }

    public void click(UUID playerId, AchievementGui menu, int slot, ClickType click) {
        if (!playerId.equals(menu.player()) || (!click.isLeftClick() && !click.isRightClick())) {
            return;
        }
        menus.act(playerId, menu, current -> {
            if (current.isPageButton(slot)) {
                current.changePage(slot);
            } else if (current.isFilterButton(slot)) {
                current.changeFilter(slot, click.isRightClick());
            } else {
                return;
            }
            update(current);
        });
    }

    public void close(UUID playerId, AchievementGui menu) {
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
