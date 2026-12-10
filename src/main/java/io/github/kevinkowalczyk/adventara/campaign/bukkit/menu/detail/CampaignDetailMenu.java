package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.detail;

import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuAction;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuLayout;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceSidebarControl;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreRenderer;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTabs;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import io.github.kevinkowalczyk.adventara.bukkit.wayfinding.Bearing;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.CampaignMenuController;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignGuidanceObjectiveCard;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignGuidanceStateCard;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignGuidanceStepCard;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignMenuTexts;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignPathNodeCard;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.view.CampaignDetailView;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.view.CampaignPathView;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Renders a campaign's path and structured next steps from a prepared, immutable view. */
public final class CampaignDetailMenu extends AdventaraMenu {

    private static final int PATH_PAGE_SIZE = 4;
    private static final int GUIDANCE_PAGE_SIZE = 7;
    private static final List<Integer> PATH_NODE_COLUMNS = List.of(1, 3, 5, 7);

    private final Player viewer;
    private final AdventaraMenu parent;
    private final MenuNavigator navigator;
    private final CampaignMenuController controller;
    private final GuidanceSidebarControl sidebarControl;
    private CampaignDetailView view;
    private int pathPage;
    private int guidancePage;

    public CampaignDetailMenu(
            Player viewer,
            AdventaraMenu parent,
            MenuNavigator navigator,
            CampaignDetailView view,
            CampaignMenuController controller,
            GuidanceSidebarControl sidebarControl
    ) {
        super(Component.text(title(view)));
        this.viewer = Objects.requireNonNull(viewer, "viewer");
        this.parent = parent;
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.view = Objects.requireNonNull(view, "view");
        this.controller = Objects.requireNonNull(controller, "controller");
        this.sidebarControl = Objects.requireNonNull(sidebarControl, "sidebarControl");
    }

    @Override
    public void open(Player player) {
        controller.prepareDetail(this);
        super.open(player);
    }

    @Override
    protected void draw() {
        MenuTabs.render(this, navigator, viewer, MenuTarget.CAMPAIGNS);
        drawPath();
        drawGuidance();
        set(MenuLayout.BACK, MenuItems.back(), MenuAction.onLeft(this::goBack));
        set(MenuLayout.CLOSE, MenuItems.close(), MenuAction.onLeft(viewer::closeInventory));
        drawCampaignAction();
        drawSidebarToggle();
        drawGuidancePager();
    }

    private void drawPath() {
        view.path().ifPresent(path -> {
            int maxPage = Math.max(0, (path.nodes().size() - 1) / PATH_PAGE_SIZE);
            pathPage = Math.clamp(pathPage, 0, maxPage);
            int start = pathPage * PATH_PAGE_SIZE;
            int end = Math.min(start + PATH_PAGE_SIZE, path.nodes().size());

            for (int index = start; index < end; index++) {
                int localIndex = index - start;
                int column = PATH_NODE_COLUMNS.get(localIndex);
                CampaignPathNodeCard card = path.nodes().get(index);
                MenuAction action = card.spoilerHidden()
                        ? new MenuAction(Map.of())
                        : MenuAction.builder().left(CampaignMenuTexts.OPEN_QUEST,
                                () -> controller.openQuest(viewer, card.questId().orElseThrow(), this)).build();
                set(MenuLayout.slot(1, column), pathItem(card, action), action);
                if (index + 1 < end) {
                    set(MenuLayout.slot(1, column + 1), MenuItems.hidden(material("minecraft:iron_chain")));
                }
            }

            if (pathPage > 0) {
                set(MenuLayout.slot(1, 0), MenuItems.previousPage(true), MenuAction.onLeft(() -> {
                    pathPage--;
                    render();
                }));
            }
            if (pathPage < maxPage) {
                set(MenuLayout.slot(1, 8), MenuItems.nextPage(true), MenuAction.onLeft(() -> {
                    pathPage++;
                    render();
                }));
            }
            if (maxPage > 0 || !path.chapterLabel().isBlank()) {
                String label = path.chapterLabel();
                if (maxPage > 0) {
                    label += CampaignMenuTexts.PATH_SEPARATOR.formatted(pathPage + 1, maxPage + 1);
                }
                set(MenuLayout.slot(2, 4), MenuItems.icon(Material.MAP,
                        LoreRenderer.title(label, MenuColor.SECONDARY), new LoreBuilder().build(), false));
            }
        });
    }

    private void drawGuidance() {
        List<CampaignGuidanceStepCard> steps = view.steps();
        int maxPage = Math.max(0, (steps.size() - 1) / GUIDANCE_PAGE_SIZE);
        guidancePage = Math.clamp(guidancePage, 0, maxPage);
        int start = guidancePage * GUIDANCE_PAGE_SIZE;
        int end = Math.min(start + GUIDANCE_PAGE_SIZE, steps.size());
        List<Integer> slots = MenuLayout.centeredRow(3, end - start);
        for (int index = start; index < end; index++) {
            CampaignGuidanceStepCard step = steps.get(index);
            MenuAction action = stepAction(step);
            set(slots.get(index - start), stepItem(step, action), action);
        }

        if (steps.isEmpty()) {
            view.stateCard().ifPresent(card -> drawStateCard(card));
        }
    }

    private void drawStateCard(CampaignGuidanceStateCard card) {
        int slot = MenuLayout.slot(3, 4);
        LoreBuilder lore = new LoreBuilder();
        card.details().forEach(lore::text);
        MenuAction action = card.chooseStoryAction()
                ? MenuAction.builder().left(CampaignMenuTexts.CHOOSE_STORY_HINT,
                        () -> controller.openOverview(viewer, this)).build()
                : new MenuAction(Map.of());
        lore.hints(action.hints());
        set(slot, MenuItems.icon(material(card.iconKey()),
                LoreRenderer.title(card.title(), MenuColor.SECONDARY), lore.build(), false), action);
    }

    private MenuAction stepAction(CampaignGuidanceStepCard step) {
        MenuAction.Builder action = MenuAction.builder();
        switch (step.action()) {
            case CLAIM_REWARD -> action.left(CampaignMenuTexts.CLAIM_REWARDS_HINT,
                    () -> controller.performStep(viewer, step, this)
            );

            case ACCEPT_FROM_JOURNAL -> action.left(CampaignMenuTexts.ACCEPT_HINT,
                    () -> controller.performStep(viewer, step, this)
            );

            case TRACK_OBJECTIVES -> {
                // Story quests are on the sidebar automatically; only manual pins toggle.
                SidebarPresence sidebar = controller.sidebarPresence(viewer, step.questId());
                if (sidebar != SidebarPresence.STORY) {
                    action.left(sidebar == SidebarPresence.PINNED
                                    ? CampaignMenuTexts.UNTRACK : CampaignMenuTexts.TRACK,
                            () -> controller.performStep(viewer, step, this)
                    );
                }

                step.location().ifPresent(ignored -> action.shiftLeft(
                                CampaignMenuTexts.WAYFIND_OBJECTIVE_HINT,
                                () -> controller.waypointTo(viewer, step)
                        )
                );
            }
            case UNLOCK_AT_NPC, ACCEPT_AT_NPC, ACCEPT_IN_DIALOGUE -> action.left(
                    CampaignMenuTexts.WAYFIND_CONTACT_HINT,
                    () -> controller.performStep(viewer, step, this)
            );
        }
        return action.build();
    }

    private ItemStack stepItem(CampaignGuidanceStepCard step, MenuAction action) {
        LoreBuilder lore = new LoreBuilder();
        for (CampaignGuidanceObjectiveCard objective : step.objectives()) {
            lore.text(objective.title(), MenuColor.TEXT)
                    .progress(objective.current(), objective.required());
        }
        locationText(step).ifPresent(text -> lore.blank().text(text, MenuColor.SECONDARY));
        SidebarPresence sidebar = step.action() == CampaignGuidanceAction.TRACK_OBJECTIVES
                ? controller.sidebarPresence(viewer, step.questId()) : SidebarPresence.HIDDEN;
        CampaignMenuTexts.sidebarLine(sidebar).ifPresent(line -> lore.blank().text(line, MenuColor.READY));
        lore.hints(action.hints());
        return MenuItems.icon(material(step.iconKey()),
                LoreRenderer.title(step.title(), actionColor(step.action())), lore.build(),
                step.glint() || sidebar.shown());
    }

    private void drawCampaignAction() {
        view.campaignStatus().ifPresent(status -> {
            if (status == CampaignStatus.LOCKED || status == CampaignStatus.COMPLETED) {
                return;
            }
            String label = status == CampaignStatus.AVAILABLE
                    ? CampaignMenuTexts.START
                    : view.tracked() ? CampaignMenuTexts.UNTRACK : CampaignMenuTexts.TRACK;
            String feedback = status == CampaignStatus.AVAILABLE
                    ? CampaignMenuTexts.START_STORY_HINT
                    : view.tracked() ? CampaignMenuTexts.HIDE_STORY_HINT
                            : CampaignMenuTexts.SHOW_STORY_HINT;
            MenuAction action = MenuAction.builder().left(label,
                    () -> controller.trackOrUntrack(viewer, this)).build();
            LoreBuilder lore = new LoreBuilder().text(feedback).hints(action.hints());
            set(MenuLayout.TOOL_LEFT,
                    MenuItems.icon(status == CampaignStatus.AVAILABLE
                                    ? Material.WRITABLE_BOOK : Material.COMPASS,
                            LoreRenderer.title(label, MenuColor.READY), lore.build(), view.tracked()),
                    action);
        });
    }

    private void drawSidebarToggle() {
        boolean enabled = sidebarControl.enabled(viewer);
        String title = enabled ? CampaignMenuTexts.GUIDANCE_SIDEBAR_ON
                : CampaignMenuTexts.GUIDANCE_SIDEBAR_OFF;
        String hint = enabled ? CampaignMenuTexts.HIDE_GUIDANCE_SIDEBAR
                : CampaignMenuTexts.SHOW_GUIDANCE_SIDEBAR;
        MenuAction action = MenuAction.builder().left(hint, () -> {
            boolean nowEnabled = sidebarControl.toggle(viewer);
            controller.info(viewer, nowEnabled
                    ? CampaignMenuTexts.SIDEBAR_ON : CampaignMenuTexts.SIDEBAR_OFF);
            render();
        }).build();
        set(MenuLayout.TOOL_LEFT_INNER,
                MenuItems.icon(enabled ? Material.COMPASS : Material.GRAY_DYE,
                        LoreRenderer.title(title, enabled ? MenuColor.ACTIVE : MenuColor.SECONDARY),
                        new LoreBuilder().text(hint).hints(action.hints()).build(), enabled), action);
    }

    private void drawGuidancePager() {
        int maxPage = Math.max(0, (view.steps().size() - 1) / GUIDANCE_PAGE_SIZE);
        if (guidancePage > 0) {
            set(MenuLayout.PREVIOUS_PAGE, MenuItems.previousPage(true), MenuAction.onLeft(() -> {
                guidancePage--;
                render();
            }));
        }
        LoreBuilder progress = new LoreBuilder();
        view.path().ifPresent(path -> progress.progress((int) path.nodes().stream()
                .filter(node -> node.symbol().equals("✔")).count(), path.nodes().size()));
        progress.text(CampaignMenuTexts.STEPS_PAGE.formatted(guidancePage + 1, maxPage + 1));
        set(MenuLayout.PAGE_INFO, MenuItems.icon(Material.WRITTEN_BOOK,
                CampaignMenuTexts.STORY_PROGRESS, MenuColor.READY, progress.build()));
        if (guidancePage < maxPage) {
            set(MenuLayout.NEXT_PAGE, MenuItems.nextPage(true), MenuAction.onLeft(() -> {
                guidancePage++;
                render();
            }));
        }
    }

    private ItemStack pathItem(CampaignPathNodeCard card, MenuAction action) {
        if (card.spoilerHidden()) {
            return MenuItems.icon(material(card.iconKey()),
                    LoreRenderer.title(card.symbol() + " " + card.title(), MenuColor.LOCKED),
                    new LoreBuilder().build(), false);
        }
        MenuColor color = card.glint() ? MenuColor.READY
                : card.symbol().equals("✔") ? MenuColor.DONE : MenuColor.AVAILABLE;
        return MenuItems.icon(material(card.iconKey()),
                LoreRenderer.title(card.symbol() + " " + card.title(), color),
                new LoreBuilder().hints(action.hints()).build(), card.glint());
    }

    private Optional<String> locationText(CampaignGuidanceStepCard step) {
        return step.location().flatMap(location -> step.locationLabel().map(label -> {
            if (!location.world().equals(viewer.getWorld().getName())) {
                return CampaignMenuTexts.locationInWorld(label, location.world());
            }
            Location current = viewer.getLocation();
            Bearing bearing = Bearing.between(current.getX(), current.getZ(), current.getYaw(),
                    location.x(), location.z());
            return CampaignMenuTexts.locationBearing(label, bearing.arrow(),
                    Math.round(bearing.horizontalDistance()), location.world());
        }));
    }

    private void goBack() {
        if (parent != null) {
            parent.open(viewer);
        } else {
            controller.openOverview(viewer, null);
        }
    }

    private static String title(CampaignDetailView view) {
        return view.campaignName()
                .or(() -> view.path().map(CampaignPathView::chapterLabel))
                .orElse(CampaignMenuTexts.OVERVIEW_TITLE);
    }

    private static MenuColor actionColor(CampaignGuidanceAction action) {
        return switch (action) {
            case CLAIM_REWARD -> MenuColor.READY;
            case TRACK_OBJECTIVES -> MenuColor.ACTIVE;
            case ACCEPT_FROM_JOURNAL, UNLOCK_AT_NPC, ACCEPT_AT_NPC, ACCEPT_IN_DIALOGUE ->
                    MenuColor.AVAILABLE;
        };
    }

    private static Material material(String iconKey) {
        Material material = Material.matchMaterial(iconKey);
        return material == null || !material.isItem() ? Material.FILLED_MAP : material;
    }

    public Player viewer() {
        return viewer;
    }

    public CampaignDetailView view() {
        return view;
    }

    public void updateView(CampaignDetailView view) {
        this.view = Objects.requireNonNull(view, "view");
    }
}
