package io.github.kevinkowalczyk.adventara.bukkit.gui.hub;

import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuAction;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuLayout;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceSidebarControl;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceSidebarTexts;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreRenderer;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuOpener;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The home of all menus: story banner on top, one tile per section below. */
final class HubMenu extends AdventaraMenu {

    static final String TITLE = "Adventara";
    static final String HEADER = "✦ Adventara";
    static final String HEADER_TEXT = "Your journal, story, skills and achievements.";
    static final String OPEN_LABEL = "Open";

    private static final int HEADER_SLOT = 4;
    private static final int BANNER_SLOT = 13;
    private static final int SIDEBAR_SLOT = 46;
    private static final List<Integer> TILE_SLOTS = List.of(28, 30, 32, 34);

    private final Player viewer;
    private final MenuNavigator navigator;
    private final GuidanceSidebarControl sidebarControl;
    private final Optional<HubBannerProvider> bannerProvider;

    HubMenu(
            Player viewer,
            MenuNavigator navigator,
            GuidanceSidebarControl sidebarControl,
            Optional<HubBannerProvider> bannerProvider
    ) {
        super(Component.text(TITLE));
        this.viewer = viewer;
        this.navigator = navigator;
        this.sidebarControl = sidebarControl;
        this.bannerProvider = bannerProvider;
    }

    @Override
    protected void draw() {
        set(HEADER_SLOT, MenuItems.icon(Material.NETHER_STAR, HEADER, MenuColor.READY,
                new LoreBuilder().text(HEADER_TEXT).build()));
        bannerProvider.ifPresent(this::drawBanner);
        drawTiles();
        drawSidebarToggle();
        set(MenuLayout.CLOSE, MenuItems.close(), MenuAction.onLeft(viewer::closeInventory));
    }

    private void drawSidebarToggle() {
        boolean enabled = sidebarControl.enabled(viewer);
        String state = enabled ? GuidanceSidebarTexts.ON : GuidanceSidebarTexts.OFF;
        MenuAction action = MenuAction.builder()
                .left(GuidanceSidebarTexts.TOGGLE_ACTION, () -> {
                    sidebarControl.toggle(viewer);
                    render();
                })
                .build();
        set(SIDEBAR_SLOT, MenuItems.icon(Material.COMPASS,
                LoreRenderer.title(GuidanceSidebarTexts.NAME + ": " + state,
                        enabled ? MenuColor.ACTIVE : MenuColor.SECONDARY),
                new LoreBuilder().text(GuidanceSidebarTexts.DESCRIPTION)
                        .hints(action.hints()).build(), enabled), action);
    }

    private void drawBanner(HubBannerProvider provider) {
        HubBanner banner = provider.banner(viewer.getUniqueId());
        MenuAction action = MenuAction.builder().left(OPEN_LABEL, () -> provider.open(viewer, this)).build();
        set(BANNER_SLOT, MenuItems.icon(Material.WRITTEN_BOOK,
                LoreRenderer.title(banner.title(), banner.focus() ? MenuColor.READY : MenuColor.TEXT),
                new LoreBuilder().append(banner.lore()).hints(action.hints()).build(),
                banner.focus()), action);
    }

    private void drawTiles() {
        List<MenuOpener> sections = navigator.sections();
        for (int index = 0; index < Math.min(sections.size(), TILE_SLOTS.size()); index++) {
            MenuOpener opener = sections.get(index);
            MenuAction action = MenuAction.builder()
                    .left(OPEN_LABEL, () -> navigator.open(viewer, opener.target()))
                    .build();
            set(TILE_SLOTS.get(index), MenuItems.icon(opener.target().icon(),
                    LoreRenderer.title(opener.target().label(), MenuColor.TEXT),
                    new LoreBuilder().append(opener.summary(viewer.getUniqueId())).hints(action.hints()).build(),
                    false), action);
        }
    }
}
