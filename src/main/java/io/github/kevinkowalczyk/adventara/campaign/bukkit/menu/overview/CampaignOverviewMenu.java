package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.overview;

import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuAction;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuLayout;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreRenderer;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTabs;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.CampaignMenuController;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignCardModel;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignMenuTexts;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.view.CampaignOverviewView;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Campaign storybook overview with status tabs, teasers, progress and start/track actions. */
public final class CampaignOverviewMenu extends AdventaraMenu {

    private static final List<CampaignStatus> STATUS_TABS = List.of(
            CampaignStatus.IN_PROGRESS,
            CampaignStatus.AVAILABLE,
            CampaignStatus.COMPLETED,
            CampaignStatus.LOCKED);

    private final Player viewer;
    private final AdventaraMenu parent;
    private final MenuNavigator navigator;
    private final CampaignMenuController controller;
    private CampaignOverviewView view;
    private CampaignStatus selectedStatus = CampaignStatus.IN_PROGRESS;
    private int page;

    public CampaignOverviewMenu(
            Player viewer,
            AdventaraMenu parent,
            MenuNavigator navigator,
            CampaignOverviewView view,
            CampaignMenuController controller
    ) {
        super(Component.text(CampaignMenuTexts.OVERVIEW_TITLE));
        this.viewer = Objects.requireNonNull(viewer, "viewer");
        this.parent = parent;
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.view = Objects.requireNonNull(view, "view");
        this.controller = Objects.requireNonNull(controller, "controller");
    }

    @Override
    public void open(Player player) {
        controller.prepareOverview(this);
        super.open(player);
    }

    @Override
    protected void draw() {
        MenuTabs.render(this, navigator, viewer, MenuTarget.CAMPAIGNS);
        drawStatusTabs();
        set(MenuLayout.BACK, MenuItems.back(), MenuAction.onLeft(this::goBack));
        set(MenuLayout.CLOSE, MenuItems.close(), MenuAction.onLeft(viewer::closeInventory));

        List<CampaignCardModel> cards = view.cards().stream()
                .filter(card -> card.status() == selectedStatus)
                .toList();
        int maxPage = Math.max(0, (cards.size() - 1) / MenuLayout.CONTENT.size());
        page = Math.clamp(page, 0, maxPage);
        if (cards.isEmpty()) {
            set(MenuLayout.slot(2, 4), MenuItems.icon(Material.FILLED_MAP,
                    view.cards().isEmpty() ? CampaignMenuTexts.NO_CAMPAIGNS : CampaignMenuTexts.NO_STORIES,
                    MenuColor.SECONDARY, new LoreBuilder().build()));
        } else {
            int start = page * MenuLayout.CONTENT.size();
            int end = Math.min(start + MenuLayout.CONTENT.size(), cards.size());
            List<Integer> slots = MenuLayout.CONTENT;
            for (int index = start; index < end; index++) {
                int slot = slots.get(index - start);
                CampaignCardModel card = cards.get(index);
                set(slot, cardItem(card), cardAction(card));
            }
        }
        pager(page, maxPage, targetPage -> {
            page = targetPage;
            render();
        });
    }

    private void drawStatusTabs() {
        for (int index = 0; index < STATUS_TABS.size(); index++) {
            CampaignStatus status = STATUS_TABS.get(index);
            boolean selected = status == selectedStatus;
            int slot = MenuLayout.SUB_TABS.get(index);
            MenuAction action = MenuAction.onLeft(() -> {
                selectedStatus = status;
                page = 0;
                render();
            });
            ItemStack tab = MenuItems.tab(tabMaterial(status), CampaignMenuTexts.statusLabel(status), selected,
                    new LoreBuilder().build());
            if (selected) {
                set(slot, tab);
            } else {
                set(slot, tab, action);
            }
        }
    }

    private ItemStack cardItem(CampaignCardModel card) {
        LoreBuilder lore = new LoreBuilder();
        card.teaserLines().forEach(lore::text);
        lore.blank().text(card.progressLabel());
        card.nextLabel().ifPresent(label -> lore.text(label, MenuColor.READY));
        card.requirementLines().forEach(line -> lore.text(line, MenuColor.ERROR));
        MenuAction action = cardAction(card);
        lore.hints(action.hints());
        return MenuItems.icon(material(card.iconKey()),
                LoreRenderer.title((card.tracked() ? "★ " : "") + card.title(), color(card.status())),
                lore.build(), card.tracked());
    }

    private MenuAction cardAction(CampaignCardModel card) {
        MenuAction.Builder action = MenuAction.builder()
                .left(CampaignMenuTexts.OPEN_STORY_HINT,
                        () -> controller.openStory(viewer, card.campaignId(), this));
        switch (card.status()) {
            case AVAILABLE -> action.right(CampaignMenuTexts.START, () -> startOrTrack(card));
            case IN_PROGRESS -> action.right(
                    card.tracked() ? CampaignMenuTexts.UNTRACK : CampaignMenuTexts.TRACK,
                    () -> startOrTrack(card));
            case LOCKED, COMPLETED -> {
                // These cards open their path, but have no state-changing secondary action.
            }
        }
        return action.build();
    }

    private void startOrTrack(CampaignCardModel card) {
        controller.startOrTrack(viewer, card, this);
    }

    private void goBack() {
        if (parent == null) {
            navigator.open(viewer, MenuTarget.HUB);
        } else {
            parent.open(viewer);
        }
    }

    public Player viewer() {
        return viewer;
    }

    public void updateView(CampaignOverviewView view) {
        this.view = Objects.requireNonNull(view, "view");
    }

    private static Material material(String iconKey) {
        Material material = Material.matchMaterial(iconKey);
        return material == null || !material.isItem() ? Material.FILLED_MAP : material;
    }

    private static Material tabMaterial(CampaignStatus status) {
        return switch (status) {
            case IN_PROGRESS -> Material.COMPASS;
            case AVAILABLE -> Material.WRITABLE_BOOK;
            case COMPLETED -> Material.EMERALD;
            case LOCKED -> Material.GRAY_STAINED_GLASS_PANE;
        };
    }

    private static MenuColor color(CampaignStatus status) {
        return switch (status) {
            case IN_PROGRESS -> MenuColor.ACTIVE;
            case AVAILABLE -> MenuColor.AVAILABLE;
            case COMPLETED -> MenuColor.DONE;
            case LOCKED -> MenuColor.LOCKED;
        };
    }
}
