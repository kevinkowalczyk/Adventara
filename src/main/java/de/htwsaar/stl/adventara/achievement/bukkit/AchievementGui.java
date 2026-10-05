package de.htwsaar.stl.adventara.achievement.bukkit;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.achievement.domain.events.*;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementService;
import de.htwsaar.stl.adventara.achievement.infrastructure.menu.*;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.util.*;

@Slf4j
@Component
public class AchievementGui {
    private static final int PREVIOUS_PAGE_SLOT = 45;
    private static final int STATUS_FILTER_SLOT = 46;
    private static final int PAGE_INFO_SLOT = 49;
    private static final int CATEGORY_FILTER_SLOT = 50;
    private static final int NEXT_PAGE_SLOT = 53;

    private final AchievementFactory factory;
    private final AchievementService achievements;
    private final AchievementRegistry registry;
    private final PlatformTaskScheduler scheduler;
    private final EventBus events;
    private final AchievementMenuCoordinator<AchievementMenu> menus;

    public AchievementGui(AchievementFactory factory, AchievementService achievements,
                          AchievementRegistry registry, PlatformTaskScheduler scheduler, EventBus events) {
        this.factory = factory;
        this.achievements = achievements;
        this.registry = registry;
        this.scheduler = scheduler;
        this.events = events;
        this.menus = new AchievementMenuCoordinator<>(scheduler);
    }

    @PostConstruct public void init() { events.register(this); }
    @PreDestroy public void destroy() { events.unregister(this); }

    public void open(UUID player) {
        menus.open(player, () -> {
            if (Bukkit.getPlayer(player) == null) return null;
            return new AchievementMenu(player);
        }, menu -> {
            render(menu);
            var online = Bukkit.getPlayer(player);
            if (online != null) online.openInventory(menu.getInventory());
        });
    }

    private void render(AchievementMenu menu) {
        var inventory = menu.getInventory();
        inventory.clear();
        try {
            var page = AchievementPages.create(achievements.overview(menu.player()), menu.pageState());
            menu.setPageCount(page.pageCount());
            if (!page.ready()) {
                inventory.setItem(22, factory.label(page.failed() ? Material.BARRIER : Material.CLOCK,
                        page.failed() ? "Achievements could not be loaded" : "Loading achievements…"));
                if (!page.failed()) scheduler.scheduleAsync(Duration.ofMillis(250), () ->
                        menus.refresh(menu.player(), menu, this::render));
                return;
            }
            for (int slot = 0; slot < page.entries().size(); slot++)
                inventory.setItem(slot, factory.createAchievementItem(page.entries().get(slot)));
            if (page.entries().isEmpty()) inventory.setItem(22, factory.label(Material.PAPER, "No matching achievements"));
            for (int slot = AchievementPages.CONTENT_SIZE; slot < 54; slot++) inventory.setItem(slot, factory.label(Material.GRAY_STAINED_GLASS_PANE, " "));
            inventory.setItem(PREVIOUS_PAGE_SLOT, factory.label(page.pageIndex() > 0 ? Material.ARROW : Material.GRAY_DYE,
                    page.pageIndex() > 0 ? "Previous page" : "First page"));
            inventory.setItem(STATUS_FILTER_SLOT, factory.label(Material.HOPPER, "Status: " + readable(menu.pageState().status().name())));
            inventory.setItem(PAGE_INFO_SLOT, factory.label(Material.BOOK, "Page " + (page.pageIndex() + 1) + " / " + page.pageCount(),
                    page.total() + " achievements"));
            inventory.setItem(CATEGORY_FILTER_SLOT, factory.label(Material.COMPASS, "Category: " +
                    (menu.pageState().category() == null ? "All" : menu.pageState().category())));
            inventory.setItem(NEXT_PAGE_SLOT, factory.label(page.pageIndex() + 1 < page.pageCount() ? Material.ARROW : Material.GRAY_DYE,
                    page.pageIndex() + 1 < page.pageCount() ? "Next page" : "Last page"));
        } catch (RuntimeException exception) {
            log.error("Could not render achievements for {}", menu.player(), exception);
            inventory.clear();
            inventory.setItem(22, factory.label(Material.BARRIER, "Achievements are unavailable"));
        }
    }

    public void click(UUID player, AchievementMenu menu, int slot) {
        if (!player.equals(menu.player()) || slot < AchievementPages.CONTENT_SIZE || slot >= 54) return;
        menus.act(player, menu, current -> {
            switch (slot) {
                case PREVIOUS_PAGE_SLOT -> current.pageState().previous();
                case STATUS_FILTER_SLOT -> current.pageState().selectStatus(current.pageState().status().next());
                case CATEGORY_FILTER_SLOT -> {
                    List<String> categories = registry.getAllAchievements().stream().map(definition -> definition.getCategory()).distinct().toList();
                    int next = categories.indexOf(current.pageState().category()) + 1;
                    current.pageState().selectCategory(next < categories.size() ? categories.get(next) : null);
                }
                case NEXT_PAGE_SLOT -> current.pageState().next(current.pageCount());
                default -> { return; }
            }
            render(current);
        });
    }

    @Subscribe public void left(de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent event) {
        menus.current(event.getPlayer()).ifPresent(menu -> menus.close(event.getPlayer(), menu));
    }

    @Subscribe public void changed(AchievementProgressChangedEvent event) { refresh(event.player()); }
    @Subscribe public void unlocked(AchievementUnlockedEvent event) { refresh(event.player()); }
    private void refresh(UUID player) { menus.current(player).ifPresent(menu -> menus.refresh(player, menu, this::render)); }

    public void close(UUID player, AchievementMenu menu) { menus.close(player, menu); }
    private static String readable(String value) {
        String lower = value.toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
