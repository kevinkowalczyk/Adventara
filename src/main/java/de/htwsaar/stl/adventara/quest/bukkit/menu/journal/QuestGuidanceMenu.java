package de.htwsaar.stl.adventara.quest.bukkit.menu.journal;

import de.htwsaar.stl.adventara.bukkit.gui.AdventaraMenu;
import de.htwsaar.stl.adventara.bukkit.gui.MenuAction;
import de.htwsaar.stl.adventara.bukkit.gui.MenuColor;
import de.htwsaar.stl.adventara.bukkit.gui.MenuItems;
import de.htwsaar.stl.adventara.bukkit.gui.MenuLayout;
import de.htwsaar.stl.adventara.bukkit.gui.MenuSounds;
import de.htwsaar.stl.adventara.bukkit.gui.MenuTabs;
import de.htwsaar.stl.adventara.bukkit.gui.MenuTarget;
import de.htwsaar.stl.adventara.bukkit.gui.Page;
import de.htwsaar.stl.adventara.bukkit.gui.Pagination;
import de.htwsaar.stl.adventara.bukkit.gui.lore.LoreBuilder;
import de.htwsaar.stl.adventara.bukkit.gui.lore.LoreRenderer;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidancePresentation;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignGuidanceTextLayout;
import de.htwsaar.stl.adventara.quest.bukkit.menu.card.QuestMenuTexts;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The tracked campaign's next steps as text pages. A transition until the campaign detail view
 * with clickable steps replaces it.
 */
final class QuestGuidanceMenu extends AdventaraMenu {

    private static final int LINES_PER_PAGE = 12;
    private static final int PAGE_SLOT = MenuLayout.slot(2, 4);

    private final Player viewer;
    private final AdventaraMenu parent;
    private final QuestMenus menus;
    private final Pagination<String> pagination = new Pagination<>();
    private final CampaignGuidanceTextLayout layout = new CampaignGuidanceTextLayout();
    private int page;

    QuestGuidanceMenu(Player viewer, AdventaraMenu parent, QuestMenus menus) {
        super(Component.text(QuestMenuTexts.GUIDANCE));
        this.viewer = viewer;
        this.parent = parent;
        this.menus = menus;
    }

    @Override
    protected void draw() {
        MenuTabs.render(this, menus.getNavigator(), viewer, MenuTarget.JOURNAL);
        CampaignGuidancePresentation guidance = menus.getJournal().guidance(viewer.getUniqueId());
        Page<String> current = pagination.page(layout.wrap(guidance, LoreBuilder.WIDTH), page, LINES_PER_PAGE);
        page = current.currentPage();

        LoreBuilder lore = new LoreBuilder().text(guidance.statusText()).blank();
        current.entries().forEach(line -> lore.text(line, MenuColor.TEXT));
        set(PAGE_SLOT, MenuItems.icon(Material.WRITTEN_BOOK,
                LoreRenderer.title(QuestMenuTexts.GUIDANCE, MenuColor.READY), lore.build(), false));

        pager(current.currentPage(), current.maxPage(), target -> {
            page = target;
            MenuSounds.page(viewer);
            render();
        });
        set(MenuLayout.BACK, MenuItems.back(), MenuAction.onLeft(() -> parent.open(viewer)));
        set(MenuLayout.CLOSE, MenuItems.close(), MenuAction.onLeft(viewer::closeInventory));
    }
}
