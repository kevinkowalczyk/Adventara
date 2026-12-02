package io.github.kevinkowalczyk.adventara.bukkit.gui.navigation;

import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuAction;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuLayout;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import java.util.List;
import org.bukkit.entity.Player;

/**
 * Renders the shared header: the hub button in slot 0 and the section tabs on the right, with the
 * current section highlighted. Slots 1-4 stay free for menu-specific sub-tabs.
 */
public final class MenuTabs {

    static final String OPEN_LABEL = "Open";

    private MenuTabs() {
    }

    /** @param current the section to highlight, or {@code null} for menus outside the sections */
    public static void render(AdventaraMenu menu, MenuNavigator navigator, Player viewer, MenuTarget current) {
        menu.set(MenuLayout.HUB, MenuItems.hub(),
                MenuAction.onLeft(
                        () -> navigator.open(viewer, MenuTarget.HUB)
                )
        );

        List<MenuTarget> sections = List.of(
                MenuTarget.JOURNAL, MenuTarget.CAMPAIGNS, MenuTarget.SKILLS, MenuTarget.ACHIEVEMENTS
        );

        for (int index = 0; index < sections.size(); index++) {
            MenuTarget target = sections.get(index);
            int slot = MenuLayout.SECTION_TABS.get(index);
            if (target == current) {
                menu.set(slot, MenuItems.tab(target.icon(), target.label(), true, Lore.empty()));
                continue;
            }
            MenuAction action = MenuAction.builder()
                    .left(OPEN_LABEL, () -> navigator.open(viewer, target))
                    .build();
            menu.set(slot, MenuItems.tab(target.icon(), target.label(), false,
                    new LoreBuilder().hints(action.hints()).build()),
                    action);
        }
    }
}
