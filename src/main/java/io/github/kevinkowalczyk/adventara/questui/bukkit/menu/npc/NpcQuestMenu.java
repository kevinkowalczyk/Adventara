package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.npc;

import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuAction;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuLayout;
import io.github.kevinkowalczyk.adventara.bukkit.gui.Page;
import io.github.kevinkowalczyk.adventara.bukkit.gui.Pagination;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTabs;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuSounds;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestMenuItems;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCard;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardAction;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestMenuTexts;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The quests one NPC offers or receives, with the same cards and clicks as the journal. */
final class NpcQuestMenu extends AdventaraMenu {

    static final String NOTHING_HERE = "No quests here right now";
    static final String NOTHING_HERE_HINT = "Come back later.";

    private final Player viewer;
    private final NpcId npcId;
    private final NpcQuestMenus menus;
    private final Pagination<QuestCard> pagination = new Pagination<>();
    private int page;

    NpcQuestMenu(Player viewer, NpcId npcId, String npcName, NpcQuestMenus menus) {
        super(Component.text(QuestMenuTexts.NPC_MENU_TITLE.formatted(npcName)));
        this.viewer = viewer;
        this.npcId = npcId;
        this.menus = menus;
    }

    @Override
    protected void draw() {
        MenuTabs.render(this, menus.getQuestMenus().getNavigator(), viewer, null);
        List<QuestCard> cards = menus.getService().cards(
                viewer.getUniqueId(), npcId, menus.getQuestMenus().getActions().trackedQuests(viewer));
        Page<QuestCard> current = pagination.page(cards, page, MenuLayout.CONTENT.size());
        page = current.currentPage();

        if (cards.isEmpty()) {
            set(MenuLayout.slot(2, 4), MenuItems.icon(Material.PAPER, NOTHING_HERE, MenuColor.SECONDARY,
                    new LoreBuilder().text(NOTHING_HERE_HINT).build()));
        }
        for (int index = 0; index < current.entries().size(); index++) {
            QuestCard card = current.entries().get(index);
            set(MenuLayout.CONTENT.get(index), QuestMenuItems.card(card), QuestMenuItems.action(card, Map.of(
                    QuestCardAction.OPEN_DETAILS, () -> menus.getQuestMenus()
                            .openDetail(viewer, card.questId(), Optional.of(npcId), this),
                    QuestCardAction.TRACK, () -> toggleTracking(card),
                    QuestCardAction.UNTRACK, () -> toggleTracking(card),
                    QuestCardAction.ACCEPT, () -> interact(card),
                    QuestCardAction.CLAIM, () -> interact(card),
                    QuestCardAction.DELIVER, () -> deliver(card))));
        }
        pager(current.currentPage(), current.maxPage(), target -> {
            page = target;
            MenuSounds.page(viewer);
            render();
        });
        set(MenuLayout.CLOSE, MenuItems.close(), MenuAction.onLeft(viewer::closeInventory));
    }

    private void toggleTracking(QuestCard card) {
        menus.getQuestMenus().getActions().toggleTracking(viewer, card.questId(), this);
    }

    private void interact(QuestCard card) {
        menus.getQuestMenus().getActions().interact(viewer, card.questId(), Optional.of(npcId), this);
    }

    private void deliver(QuestCard card) {
        NpcDeliveryFeedback.Message message = NpcDeliveryFeedback.of(
                menus.getService().deliver(viewer.getUniqueId(), npcId, card.questId()));
        if (message.success()) {
            menus.getFeedback().success(viewer, message.text());
        } else {
            menus.getFeedback().error(viewer, message.text());
        }
        render();
    }
}
