package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.journal;

import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.ClickKind;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuAction;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuLayout;
import io.github.kevinkowalczyk.adventara.bukkit.gui.Page;
import io.github.kevinkowalczyk.adventara.bukkit.gui.Pagination;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreRenderer;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreSegment;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTabs;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuSounds;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidancePresentation;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestMenuItems;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestMenus;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCard;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardAction;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestMenuTexts;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The quest journal: status tabs in the header, quest cards in the content area, scope, pages and
 * guidance in the toolbar. Created and used only in the viewer's context.
 */
public final class QuestJournalMenu extends AdventaraMenu {

    private static final Map<QuestJournalTab, Material> TAB_ICONS = Map.of(
            QuestJournalTab.READY_AND_ACTIVE, Material.YELLOW_DYE,
            QuestJournalTab.AVAILABLE, Material.WHITE_DYE,
            QuestJournalTab.LOCKED, Material.GRAY_DYE,
            QuestJournalTab.COMPLETED, Material.LIME_DYE);

    private final Player viewer;
    private final QuestMenus menus;
    private final Pagination<QuestCard> pagination = new Pagination<>();

    private QuestJournalTab tab = QuestJournalTab.READY_AND_ACTIVE;
    private QuestJournalScope scope = QuestJournalScope.EVERYTHING;
    private int page;

    public QuestJournalMenu(Player viewer, QuestMenus menus) {
        super(Component.text(QuestMenuTexts.JOURNAL_TITLE));
        this.viewer = viewer;
        this.menus = menus;
    }

    @Override
    protected void draw() {
        MenuTabs.render(this, menus.getNavigator(), viewer, MenuTarget.JOURNAL);
        drawStatusTabs();
        drawCards();
        drawToolbar();
    }

    private void drawStatusTabs() {
        QuestJournalTab[] tabs = QuestJournalTab.values();
        for (int index = 0; index < tabs.length; index++) {
            QuestJournalTab candidate = tabs[index];
            boolean selected = candidate == tab;
            MenuAction action = selected ? MenuAction.builder().build() : MenuAction.builder()
                    .left("Show", () -> {
                        tab = candidate;
                        page = 0;
                        render();
                    })
                    .build();
            set(MenuLayout.SUB_TABS.get(index), MenuItems.tab(TAB_ICONS.get(candidate), candidate.title(), selected,
                    new LoreBuilder().hints(action.hints()).build()), action);
        }
    }

    private void drawCards() {
        List<QuestCard> cards = menus.getJournal().cards(
                viewer.getUniqueId(), scope, tab, menus.getActions().trackedQuests(viewer));
        Page<QuestCard> current = pagination.page(cards, page, MenuLayout.CONTENT.size());
        page = current.currentPage();

        if (cards.isEmpty()) {
            set(MenuLayout.slot(2, 4), MenuItems.icon(Material.PAPER, QuestMenuTexts.NO_QUESTS, MenuColor.SECONDARY,
                    new LoreBuilder().text(QuestMenuTexts.NO_QUESTS_HINT).build()));
        }
        for (int index = 0; index < current.entries().size(); index++) {
            QuestCard card = current.entries().get(index);
            set(MenuLayout.CONTENT.get(index), QuestMenuItems.card(card), QuestMenuItems.action(card, Map.of(
                    QuestCardAction.OPEN_DETAILS, () -> menus.openDetail(viewer, card.questId(), Optional.empty(), this),
                    QuestCardAction.TRACK, () -> menus.getActions().toggleTracking(viewer, card.questId(), this),
                    QuestCardAction.UNTRACK, () -> menus.getActions().toggleTracking(viewer, card.questId(), this),
                    QuestCardAction.ACCEPT, () -> menus.getActions().interact(viewer, card.questId(), Optional.empty(), this),
                    QuestCardAction.CLAIM, () -> menus.getActions().interact(viewer, card.questId(), Optional.empty(), this))));
        }
        pager(current.currentPage(), current.maxPage(), target -> {
            page = target;
            MenuSounds.page(viewer);
            render();
        });
    }

    private void drawToolbar() {
        set(MenuLayout.BACK, MenuItems.back(),
                MenuAction.onLeft(() -> menus.getNavigator().open(viewer, MenuTarget.HUB)));
        drawScope();
        drawGuidance();
        set(MenuLayout.CLOSE, MenuItems.close(), MenuAction.onLeft(viewer::closeInventory));
    }

    private void drawScope() {
        MenuAction action = MenuAction.builder()
                .on(ClickKind.LEFT, QuestMenuTexts.NEXT_SCOPE, () -> changeScope(scope.next()))
                .on(ClickKind.RIGHT, QuestMenuTexts.PREVIOUS_SCOPE, () -> changeScope(scope.previous()))
                .build();
        LoreBuilder lore = new LoreBuilder();
        for (QuestJournalScope candidate : QuestJournalScope.values()) {
            boolean selected = candidate == scope;
            lore.line(LoreSegment.of((selected ? "▶ " : "  ") + candidate.label(),
                    selected ? MenuColor.READY : MenuColor.SECONDARY));
        }
        set(MenuLayout.TOOL_LEFT, MenuItems.icon(Material.SPYGLASS,
                LoreRenderer.title(QuestMenuTexts.SCOPE + scope.label(), MenuColor.TEXT),
                lore.hints(action.hints()).build(), false), action);
    }

    private void changeScope(QuestJournalScope next) {
        scope = next;
        page = 0;
        render();
    }

    private void drawGuidance() {
        CampaignGuidancePresentation guidance = menus.getJournal().guidance(viewer.getUniqueId());
        MenuAction action = MenuAction.builder()
                .left(QuestMenuTexts.GUIDANCE_OPEN, () -> menus.openGuidance(viewer, this))
                .build();
        LoreBuilder lore = new LoreBuilder();
        guidance.highlightedStep().ifPresentOrElse(
                step -> lore.text(step, MenuColor.READY),
                () -> lore.text(guidance.statusText()));
        set(MenuLayout.TOOL_RIGHT_INNER, MenuItems.icon(Material.WRITTEN_BOOK,
                LoreRenderer.title(QuestMenuTexts.GUIDANCE, MenuColor.READY),
                lore.hints(action.hints()).build(), guidance.highlightedStep().isPresent()), action);
    }
}
