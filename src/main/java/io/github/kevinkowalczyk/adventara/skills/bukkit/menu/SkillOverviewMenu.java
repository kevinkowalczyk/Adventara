package io.github.kevinkowalczyk.adventara.skills.bukkit.menu;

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
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card.SkillCardModel;
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card.SkillMenuTexts;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Four summary cards in a stable order, sharing the kit navigation. */
public final class SkillOverviewMenu extends AdventaraMenu {
    private final Player viewer;
    private final MenuNavigator navigator;
    private final List<SkillCardModel> cards;
    private final int total;
    private final SkillMenuController controller;

    public SkillOverviewMenu(Player viewer, MenuNavigator navigator, List<SkillCardModel> cards,
            int total, SkillMenuController controller) {
        super(Component.text(SkillMenuTexts.TITLE));
        this.viewer = viewer;
        this.navigator = navigator;
        this.cards = List.copyOf(cards);
        this.total = total;
        this.controller = controller;
    }

    @Override
    protected void draw() {
        MenuTabs.render(this, navigator, viewer, MenuTarget.SKILLS);
        set(13, MenuItems.icon(Material.EXPERIENCE_BOTTLE,
                SkillMenuTexts.TOTAL_LEVEL + total, MenuColor.READY, Lore.empty()));
        for (int index = 0; index < cards.size(); index++) {
            SkillCardModel card = cards.get(index);
            MenuAction action = MenuAction.builder().left(SkillMenuTexts.OPEN_DETAIL,
                    () -> controller.openDetail(viewer, card.skill())).build();
            set(SkillSelectionLayout.slotForItem(index, cards.size()) + 9,
                    SkillMenuItems.card(card.iconKey(), card.title(),
                            new LoreBuilder().append(card.lore()).hints(action.hints()).build(),
                            MenuColor.TEXT, false), action);
        }
        set(MenuLayout.BACK, MenuItems.back(),
                MenuAction.onLeft(() -> navigator.open(viewer, MenuTarget.HUB)));
        set(MenuLayout.CLOSE, MenuItems.close(), MenuAction.onLeft(viewer::closeInventory));
    }
}
