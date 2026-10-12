package de.htwsaar.stl.adventara.skills.bukkit.menu;

import de.htwsaar.stl.adventara.bukkit.gui.style.MenuSounds;
import de.htwsaar.stl.adventara.bukkit.gui.AdventaraMenu;
import de.htwsaar.stl.adventara.bukkit.gui.MenuAction;
import de.htwsaar.stl.adventara.bukkit.gui.MenuLayout;
import de.htwsaar.stl.adventara.bukkit.gui.lore.Lore;
import de.htwsaar.stl.adventara.bukkit.gui.lore.LoreBuilder;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuNavigator;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuTabs;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuTarget;
import de.htwsaar.stl.adventara.bukkit.gui.style.MenuColor;
import de.htwsaar.stl.adventara.bukkit.gui.style.MenuItems;
import de.htwsaar.stl.adventara.skills.bukkit.menu.card.AbilityCardModel;
import de.htwsaar.stl.adventara.skills.bukkit.menu.card.SkillCardModel;
import de.htwsaar.stl.adventara.skills.bukkit.menu.card.SkillDetailView;
import de.htwsaar.stl.adventara.skills.bukkit.menu.card.SkillLevelRoad;
import de.htwsaar.stl.adventara.skills.bukkit.menu.card.SkillMenuTexts;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Renders abilities and one road for the entire skill; queries/actions belong to the controller. */
public final class SkillDetailMenu extends AdventaraMenu {
    private final Player viewer;
    private final MenuNavigator navigator;
    private final SkillMenuController controller;
    private SkillDetailView view;
    private int abilityPage;
    private Runnable cancelRefresh = () -> { };

    public SkillDetailMenu(Player viewer, MenuNavigator navigator, SkillDetailView view,
            SkillMenuController controller) {
        super(Component.text(SkillMenuTexts.name(view.skill())));
        this.viewer = viewer;
        this.navigator = navigator;
        this.view = view;
        this.controller = controller;
    }

    public Player viewer() { return viewer; }
    public SkillDetailView view() { return view; }
    public void update(SkillDetailView view) { this.view = view; }
    public void cancelRefresh(Runnable cancel) { this.cancelRefresh = cancel; }

    @Override
    public void onClose(Player player) {
        cancelRefresh.run();
    }

    @Override
    protected void draw() {
        MenuTabs.render(this, navigator, viewer, MenuTarget.SKILLS);
        for (int index = 0; index < SkillCardModel.ORDER.size(); index++) {
            var skill = SkillCardModel.ORDER.get(index);
            set(MenuLayout.SUB_TABS.get(index), MenuItems.tab(SkillMenuItems.material(SkillCardModel.icon(skill)),
                    SkillMenuTexts.name(skill), view.skill() == skill, Lore.empty()),
                    MenuAction.onLeft(() -> controller.openDetail(viewer, skill)));
        }
        int abilityPages = Math.max(1, (view.abilities().size() + 6) / 7);
        abilityPage = Math.clamp(abilityPage, 0, abilityPages - 1);
        var visible = view.abilities().stream().skip(abilityPage * 7L).limit(7).toList();
        var slots = MenuLayout.centeredRow(1, visible.size());
        for (int index = 0; index < visible.size(); index++) {
            AbilityCardModel card = visible.get(index);
            MenuAction action = card.activationAvailable()
                    ? MenuAction.builder().shiftLeft(SkillMenuTexts.ACTIVATE,
                            () -> controller.activate(this, card.ability())).build()
                    : MenuAction.builder().build();
            set(slots.get(index), SkillMenuItems.card(card.iconKey(), card.title(),
                    new LoreBuilder().append(card.lore()).hints(action.hints()).build(),
                    MenuColor.TEXT, card.active()), action);
        }
        if (visible.isEmpty()) {
            set(13, MenuItems.icon(Material.PAPER, SkillMenuTexts.NO_ABILITIES, MenuColor.SECONDARY,
                    new LoreBuilder().text(SkillMenuTexts.NO_ABILITIES_DETAIL).build()));
        }
        for (int index = 0; index < view.road().tiles().size(); index++) {
            var tile = view.road().tiles().get(index);
            int slot = MenuLayout.slot(2, 1) + SnakeLayout.slotForLevel(index + 1, SkillLevelRoad.ROWS, SkillLevelRoad.COLUMNS);
            set(slot, tile.hidden() ? MenuItems.hidden(SkillMenuItems.material(tile.iconKey()))
                    : SkillMenuItems.card(tile.iconKey(), SkillMenuTexts.level(tile.level()),
                            tile.lore(), tile.glint() ? MenuColor.READY : MenuColor.SECONDARY, tile.glint()));
        }
        pager(view.road().currentPage(), view.road().maxPage(), page -> {
            MenuSounds.page(viewer);
            controller.refresh(this, page);
        });
        set(MenuLayout.BACK, MenuItems.back(),
                MenuAction.onLeft(() -> navigator.open(viewer, MenuTarget.HUB)));
        set(MenuLayout.TOOL_LEFT, MenuItems.icon(Material.BOOK, SkillMenuTexts.ALL_SKILLS,
                MenuColor.TEXT, Lore.empty()), MenuAction.onLeft(() -> controller.openOverview(viewer)));
        if (abilityPages > 1) {
            set(MenuLayout.TOOL_RIGHT_INNER, MenuItems.nextPage(true), MenuAction.onLeft(() -> {
                abilityPage = (abilityPage + 1) % abilityPages;
                render();
            }));
        }
        set(MenuLayout.CLOSE, MenuItems.close(), MenuAction.onLeft(viewer::closeInventory));
    }
}
