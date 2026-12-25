package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.detail;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuAction;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuLayout;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreRenderer;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTabs;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.StatusStyle;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignSummary;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestMenuItems;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestMenus;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardAction;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetail.ObjectiveEntry;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetail.RequirementEntry;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetail.RewardEntry;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetail;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestMenuTexts;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * One quest in full: story, status and campaign on top, then objectives, rewards as real items and
 * requirements, one row each, with the main action in the toolbar.
 */
public final class QuestDetailMenu extends AdventaraMenu {

    static final String UNAVAILABLE = "This quest is no longer available.";

    private static final int STORY_SLOT = 10;
    private static final int STATUS_SLOT = 13;
    private static final int CAMPAIGN_SLOT = 16;
    private static final int OBJECTIVE_ROW = 2;
    private static final int REWARD_ROW = 3;
    private static final int REQUIREMENT_ROW = 4;

    private final Player viewer;
    private final QuestId questId;
    private final Optional<NpcId> npcId;
    private final AdventaraMenu parent;
    private final QuestMenus menus;

    public QuestDetailMenu(Player viewer, QuestId questId, Optional<NpcId> npcId, AdventaraMenu parent, QuestMenus menus) {
        super(Component.text(menus.getJournal().questName(questId)));
        this.viewer = viewer;
        this.questId = questId;
        this.npcId = npcId;
        this.parent = parent;
        this.menus = menus;
    }

    @Override
    protected void draw() {
        MenuTabs.render(this, menus.getNavigator(), viewer, MenuTarget.JOURNAL);
        set(MenuLayout.BACK, MenuItems.back(), MenuAction.onLeft(() -> parent.open(viewer)));
        set(MenuLayout.CLOSE, MenuItems.close(), MenuAction.onLeft(viewer::closeInventory));

        Optional<QuestDetail> detail = menus.getJournal().detail(
                viewer.getUniqueId(), questId, menus.getActions().trackedQuests(viewer), npcId);
        if (detail.isEmpty()) {
            set(MenuLayout.slot(2, 4), MenuItems.icon(Material.PAPER, UNAVAILABLE, MenuColor.LOCKED,
                    new LoreBuilder().build()));
            return;
        }
        drawHeader(detail.get());
        drawRow(OBJECTIVE_ROW, QuestMenuTexts.OBJECTIVES, detail.get().objectives().stream()
                .map(this::objectiveItem).toList());
        drawRow(REWARD_ROW, QuestMenuTexts.REWARDS, detail.get().rewards().stream()
                .map(this::rewardItem).toList());
        drawRequirements(detail.get());
        drawPrimaryAction(detail.get());
        drawWayfinding();
    }

    private void drawWayfinding() {
        menus.getWayfinding().target(viewer.getUniqueId(), questId).ifPresent(target -> {
            MenuAction action = MenuAction.builder().left(QuestMenuTexts.SHOW_WAY,
                    () -> menus.getWayfinding().showWay(viewer, questId)).build();
            set(MenuLayout.TOOL_RIGHT_INNER, MenuItems.icon(Material.COMPASS,
                    LoreRenderer.title(QuestMenuTexts.SHOW_WAY, MenuColor.ACTIVE),
                    new LoreBuilder().text(target.label()).hints(action.hints()).build(), false),
                    action);
        });
    }

    private void drawHeader(QuestDetail detail) {
        set(STORY_SLOT, MenuItems.icon(Material.WRITABLE_BOOK,
                LoreRenderer.title(detail.style().symbol() + " " + detail.name(), detail.style().color()),
                new LoreBuilder().heading(QuestMenuTexts.DESCRIPTION).append(detail.story()).build(),
                false));

        LoreBuilder status = new LoreBuilder();
        QuestMenuTexts.sidebarLine(detail.sidebar()).ifPresent(line -> status.text(line, MenuColor.READY));
        set(STATUS_SLOT, MenuItems.icon(statusIcon(detail.style()),
                LoreRenderer.title(detail.statusLabel(), detail.style().color()), status.build(),
                detail.style() == StatusStyle.READY));

        detail.campaign().ifPresentOrElse(campaign -> drawCampaign(detail, campaign),
                () -> set(CAMPAIGN_SLOT, MenuItems.icon(Material.PAPER, QuestMenuTexts.SIDE_QUEST, MenuColor.TEXT,
                        new LoreBuilder().text(QuestMenuTexts.NOT_IN_CAMPAIGN).build())));
    }

    private void drawCampaign(QuestDetail detail, CampaignSummary campaign) {
        MenuAction action = MenuAction.builder()
                .left(QuestMenuTexts.OPEN_STORY,
                        () -> menus.openCampaign(viewer, campaign.campaignId(), this))
                .build();
        int position = campaign.positionOf(detail.questId()) + 1;
        set(CAMPAIGN_SLOT, MenuItems.icon(Material.FILLED_MAP, LoreRenderer.title(campaign.name(), MenuColor.TEXT),
                new LoreBuilder()
                        .text(QuestMenuTexts.CAMPAIGN_LINK)
                        .text("Quest " + position + " of " + campaign.questIds().size())
                        .hints(action.hints())
                        .build(), false), action);
    }

    private void drawRow(int row, String label, List<ItemStack> items) {
        set(MenuLayout.slot(row, 0), MenuItems.icon(Material.GRAY_STAINED_GLASS_PANE,
                LoreRenderer.title(label, MenuColor.HEADING), new LoreBuilder().build(), false));
        fill(MenuLayout.centeredRow(row, items.size()), items);
    }

    private ItemStack objectiveItem(ObjectiveEntry objective) {
        LoreBuilder lore = new LoreBuilder();
        objective.details().forEach(line -> lore.text(line, MenuColor.SECONDARY));
        lore.blank().progress(objective.current(), objective.required());
        return MenuItems.icon(QuestMenuItems.material(objective.iconKey(), objective.fallbackIconKey()),
                LoreRenderer.title((objective.done() ? "✔ " : "➜ ") + objective.title(),
                        objective.done() ? MenuColor.DONE : MenuColor.TEXT),
                lore.build(), false);
    }

    private ItemStack rewardItem(RewardEntry reward) {
        return MenuItems.icon(QuestMenuItems.material(reward.iconKey(), "minecraft:chest"), reward.amount(),
                LoreRenderer.title(reward.label(), MenuColor.READY), new LoreBuilder().build(), reward.glint());
    }

    private void drawRequirements(QuestDetail detail) {
        if (detail.requirements().isEmpty()) {
            drawRow(REQUIREMENT_ROW, QuestMenuTexts.REQUIREMENTS, List.of(MenuItems.icon(
                    Material.LIME_STAINED_GLASS_PANE, QuestMenuTexts.NO_REQUIREMENTS, MenuColor.DONE,
                    new LoreBuilder().build())));
            return;
        }
        drawRow(REQUIREMENT_ROW, QuestMenuTexts.REQUIREMENTS, detail.requirements().stream()
                .map(this::requirementItem)
                .toList());
    }

    private ItemStack requirementItem(RequirementEntry requirement) {
        return MenuItems.icon(
                requirement.met() ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE,
                (requirement.met() ? "✔ " : "✖ ") + requirement.label(),
                requirement.met() ? MenuColor.DONE : MenuColor.ERROR,
                new LoreBuilder().build());
    }

    private void drawPrimaryAction(QuestDetail detail) {
        if (detail.primaryAction().isEmpty()) {
            if (detail.style() == StatusStyle.LOCKED) {
                set(MenuLayout.PAGE_INFO, MenuItems.icon(Material.GRAY_DYE, detail.statusLabel(), MenuColor.LOCKED, new LoreBuilder().text(QuestMenuTexts.LOCKED_REASON).build()));
            }
            return;
        }
        QuestCardAction primary = detail.primaryAction().get();
        Runnable handler = switch (primary) {
            case TRACK, UNTRACK -> () -> menus.getActions().toggleTracking(viewer, questId, this);
            default -> () -> menus.getActions().interact(viewer, questId, npcId, this);
        };
        MenuAction action = MenuAction.builder().left(primary.label(), handler).build();
        set(MenuLayout.PAGE_INFO, MenuItems.icon(primaryIcon(primary),
                LoreRenderer.title(primary.label(), MenuColor.READY),
                new LoreBuilder().hints(action.hints()).build(),
                primary == QuestCardAction.CLAIM), action);
    }

    private static Material primaryIcon(QuestCardAction action) {
        return switch (action) {
            case ACCEPT -> Material.WRITABLE_BOOK;
            case CLAIM -> Material.CHEST;
            case TRACK, UNTRACK -> Material.COMPASS;
            case DELIVER -> Material.HOPPER;
            case OPEN_DETAILS -> Material.BOOK;
        };
    }

    private static Material statusIcon(StatusStyle style) {
        return switch (style) {
            case READY -> Material.YELLOW_DYE;
            case ACTIVE -> Material.LIGHT_BLUE_DYE;
            case AVAILABLE -> Material.WHITE_DYE;
            case LOCKED -> Material.GRAY_DYE;
            case DONE -> Material.LIME_DYE;
        };
    }
}
