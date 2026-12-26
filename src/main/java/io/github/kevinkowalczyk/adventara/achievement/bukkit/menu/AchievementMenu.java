package io.github.kevinkowalczyk.adventara.achievement.bukkit.menu;

import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementOverview;
import io.github.kevinkowalczyk.adventara.achievement.bukkit.AchievementMenuController;
import io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.card.AchievementCardModel;
import io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.card.AchievementCategoryTabs;
import io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.card.AchievementHeaderModel;
import io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.card.AchievementIcons;
import io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.card.AchievementMenuTexts;
import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuAction;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuLayout;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTabs;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Snapshot-only rendering with independent category windows and content pages. */
public final class AchievementMenu extends AdventaraMenu {
    private final Player viewer;
    private final MenuNavigator navigator;
    private final AchievementMenuController controller;
    private final ZoneId serverZone;
    private final AchievementPageState navigation = new AchievementPageState();
    private AchievementOverview overview = new AchievementOverview(false, List.of());
    private int categoryPage;
    private boolean unavailable;

    public AchievementMenu(Player viewer, MenuNavigator navigator, AchievementMenuController controller,
            ZoneId serverZone) {
        super(Component.text(AchievementMenuTexts.TITLE));
        this.viewer = viewer;
        this.navigator = navigator;
        this.controller = controller;
        this.serverZone = serverZone;
    }

    public UUID player() { return viewer.getUniqueId(); }

    public void update(AchievementOverview overview) {
        this.overview = overview;
        this.unavailable = false;
        render();
    }

    public void renderUnavailable() {
        unavailable = true;
        render();
    }

    @Override
    public void onClose(Player player) {
        controller.close(player.getUniqueId(), this);
    }

    @Override
    protected void draw() {
        MenuTabs.render(this, navigator, viewer, MenuTarget.ACHIEVEMENTS);
        set(MenuLayout.BACK, MenuItems.back(),
                MenuAction.onLeft(() -> navigator.open(viewer, MenuTarget.HUB)));
        set(MenuLayout.CLOSE, MenuItems.close(), MenuAction.onLeft(viewer::closeInventory));
        if (unavailable || !overview.ready()) {
            boolean failed = unavailable || overview.failed();
            set(22, MenuItems.icon(failed ? Material.BARRIER : Material.CLOCK,
                    unavailable ? AchievementMenuTexts.UNAVAILABLE
                            : failed ? AchievementMenuTexts.FAILED : AchievementMenuTexts.LOADING,
                    failed ? MenuColor.ERROR : MenuColor.SECONDARY, Lore.empty()));
            return;
        }
        List<String> categories = overview.entries().stream()
                .map(entry -> entry.achievement().category()).distinct().sorted().toList();
        if (navigation.category() != null && !categories.contains(navigation.category())) {
            navigation.selectCategory(null);
        }
        renderCategoryTabs(categories);
        var header = AchievementHeaderModel.from(overview);
        set(13, MenuItems.icon(Material.EXPERIENCE_BOTTLE, header.title(), MenuColor.READY, header.lore()));
        AchievementPage page = AchievementPages.create(overview, navigation);
        for (int index = 0; index < page.entries().size(); index++) {
            var card = AchievementCardModel.from(page.entries().get(index), serverZone);
            set(MenuLayout.CONTENT.get(index + 7), MenuItems.icon(material(card.iconKey()),
                    Component.text(card.title(), TextColor.color(card.titleColor())), card.lore(), card.glint()));
        }
        if (page.entries().isEmpty()) {
            set(31, MenuItems.icon(Material.PAPER, overview.entries().isEmpty()
                    ? AchievementMenuTexts.NO_ACHIEVEMENTS : AchievementMenuTexts.EMPTY, MenuColor.SECONDARY, Lore.empty()));
        }
        pager(page.pageIndex(), page.pageCount() - 1, requested -> {
            if (requested > navigation.pageIndex()) {
                navigation.next(page.pageCount());
            } else {
                navigation.previous();
            }
            render();
        });
        MenuAction filterAction = MenuAction.builder()
                .left(AchievementMenuTexts.NEXT_STATUS, () -> {
                    navigation.selectStatus(navigation.status().next());
                    render();
                }).right(AchievementMenuTexts.PREVIOUS_STATUS, () -> {
                    navigation.selectStatus(navigation.status().previous());
                    render();
                }).build();
        LoreBuilder filterLore = new LoreBuilder();
        for (AchievementStatusFilter filter : AchievementStatusFilter.values()) {
            filterLore.text(AchievementMenuTexts.filter(filter), filter == navigation.status()
                    ? MenuColor.READY : MenuColor.SECONDARY);
        }
        set(MenuLayout.TOOL_LEFT, MenuItems.icon(Material.HOPPER,
                AchievementMenuTexts.filterTitle(navigation.status()), MenuColor.TEXT,
                filterLore.hints(filterAction.hints()).build()), filterAction);
    }

    private void renderCategoryTabs(List<String> categories) {
        var tabs = AchievementCategoryTabs.page(categories, categoryPage);
        categoryPage = tabs.currentPage();
        for (int index = 0; index < tabs.entries().size(); index++) {
            var tab = tabs.entries().get(index);
            MenuAction action = MenuAction.builder().left(AchievementMenuTexts.SHOW_CATEGORY, () -> {
                navigation.selectCategory(tab.category());
                render();
            }).build();
            set(MenuLayout.SUB_TABS.get(index), MenuItems.tab(material(tab.category() == null
                            ? "minecraft:paper" : AchievementIcons.forCategory(tab.category())),
                    tab.label(), Objects.equals(navigation.category(), tab.category()),
                    new LoreBuilder().hints(action.hints()).build()), action);
        }
        if (categoryPage > 0) {
            set(MenuLayout.TOOL_LEFT_INNER, MenuItems.icon(Material.ARROW,
                    AchievementMenuTexts.PREVIOUS_CATEGORIES, MenuColor.TEXT, Lore.empty()),
                    MenuAction.onLeft(() -> { categoryPage--; render(); }));
        }
        if (categoryPage < tabs.maxPage()) {
            set(MenuLayout.TOOL_RIGHT_INNER, MenuItems.icon(Material.ARROW,
                    AchievementMenuTexts.NEXT_CATEGORIES, MenuColor.TEXT, Lore.empty()),
                    MenuAction.onLeft(() -> { categoryPage++; render(); }));
        }
    }

    private static Material material(String key) {
        Material material = Material.matchMaterial(key);
        return material != null && material.isItem() ? material : Material.PAPER;
    }
}
