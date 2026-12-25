package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreSegment;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.StatusStyle;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignSummary;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestView;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Builds short quest cards (at most about ten lines) for the journal and NPC menus. Details live in
 * the detail view; a card shows status, story, progress, the first objectives and its clicks.
 */
public final class QuestCardModel {

    static final int MAX_OBJECTIVES = 4;
    static final int MAX_REQUIREMENTS = 2;

    private QuestCardModel() {
    }

    /**
     * @param campaign the campaign the quest belongs to, if any
     * @param sidebar whether the quest is on the sidebar, pinned or through the tracked story
     * @param questNames resolves quest ids in requirements to names
     */
    public static QuestCard journalCard(
            QuestView view,
            Optional<CampaignSummary> campaign,
            SidebarPresence sidebar,
            Function<QuestId, String> questNames
    ) {
        List<QuestCardAction> actions = new ArrayList<>();
        actions.add(QuestCardAction.OPEN_DETAILS);
        trackingAction(view.status(), sidebar).ifPresent(actions::add);
        switch (view.status()) {
            case UNLOCKED -> actions.add(QuestCardAction.ACCEPT);
            case READY -> actions.add(QuestCardAction.CLAIM);
            default -> {
            }
        }
        return card(view, campaign, sidebar, questNames, actions, Map.of(), Optional.empty());
    }

    /**
     * A card in the menu of the NPC {@code npcId}. Locked quests this NPC can unlock are accepted
     * in one click; deliveries show how much of the item the player carries.
     *
     * @param carriedByObjective per delivery objective key: matching items in the player's inventory
     */
    public static QuestCard npcCard(
            QuestView view,
            Optional<CampaignSummary> campaign,
            SidebarPresence sidebar,
            Function<QuestId, String> questNames,
            NpcId npcId,
            Map<ObjectiveKey, Integer> carriedByObjective
    ) {
        List<QuestCardAction> actions = new ArrayList<>();
        actions.add(QuestCardAction.OPEN_DETAILS);
        trackingAction(view.status(), sidebar).ifPresent(actions::add);
        switch (view.status()) {
            case LOCKED -> {
                if (unmetRequirements(view).isEmpty()) {
                    actions.add(QuestCardAction.ACCEPT);
                }
            }
            case UNLOCKED -> actions.add(QuestCardAction.ACCEPT);
            case READY -> actions.add(QuestCardAction.CLAIM);
            case ACTIVE -> {
                if (deliveriesTo(view, npcId).stream()
                        .anyMatch(objective -> deliverable(view, objective, carriedByObjective) > 0)) {
                    actions.add(QuestCardAction.DELIVER);
                }
            }
            default -> {
            }
        }
        return card(view, campaign, sidebar, questNames, actions, carriedByObjective, Optional.of(npcId));
    }

    /** Delivery objectives assigned to this NPC that still need items. */
    public static List<DeliveryObjective> deliveriesTo(QuestView view, NpcId npcId) {
        return view.quest().objectives().stream()
                .filter(DeliveryObjective.class::isInstance)
                .map(DeliveryObjective.class::cast)
                .filter(objective -> objective.npcId().equals(npcId))
                .filter(objective -> QuestObjectives.current(view, objective) < objective.getAmount())
                .toList();
    }

    private static int deliverable(QuestView view, DeliveryObjective objective, Map<ObjectiveKey, Integer> carriedByObjective) {
        int remaining = objective.getAmount() - QuestObjectives.current(view, objective);
        return Math.min(remaining, carriedByObjective.getOrDefault(objective.getKey(), 0));
    }

    /** Story quests are shown automatically, so only manual pins can be toggled. */
    private static Optional<QuestCardAction> trackingAction(QuestStatus status, SidebarPresence sidebar) {
        return switch (sidebar) {
            case STORY -> Optional.empty();
            case PINNED -> Optional.of(QuestCardAction.UNTRACK);
            case HIDDEN -> status == QuestStatus.ACTIVE ? Optional.of(QuestCardAction.TRACK) : Optional.empty();
        };
    }

    private static QuestCard card(
            QuestView view,
            Optional<CampaignSummary> campaign,
            SidebarPresence sidebar,
            Function<QuestId, String> questNames,
            List<QuestCardAction> actions,
            Map<ObjectiveKey, Integer> carriedByObjective,
            Optional<NpcId> npcId
    ) {
        Quest quest = view.quest();
        StatusStyle style = QuestMenuTexts.style(view.status());
        LoreBuilder lore = new LoreBuilder()
                .text(campaign.map(CampaignSummary::name).orElse(QuestMenuTexts.SIDE_QUEST)
                        + " · " + QuestMenuTexts.typeLabel(quest.questType()))
                .text(QuestMenuTexts.statusLabel(view.status()), style.color());
        QuestMenuTexts.sidebarLine(sidebar).ifPresent(line -> lore.text(line, MenuColor.READY));
        lore.blank();

        if (view.status() == QuestStatus.ACTIVE || view.status() == QuestStatus.READY) {
            lore.progress(QuestObjectives.currentTotal(view), QuestObjectives.requiredTotal(view));
        }
        appendObjectives(lore, view);
        npcId.ifPresent(npc -> appendCarried(lore, view, npc, carriedByObjective));
        if (view.status() == QuestStatus.LOCKED) {
            appendUnmetRequirements(lore, view, questNames);
        }

        actions.stream().map(QuestCardAction::hint).forEach(hint -> lore.hint(hint.click(), hint.label()));
        return new QuestCard(quest.id(), style.symbol() + " " + quest.name(), style,
                view.status() == QuestStatus.READY || sidebar.shown(), lore.build(), actions,
                QuestIcons.iconKey(quest), QuestIcons.fallbackKey(quest.questType()));
    }

    private static void appendObjectives(LoreBuilder lore, QuestView view) {
        List<Objective> objectives = view.quest().objectives();
        for (Objective objective : objectives.subList(0, Math.min(objectives.size(), MAX_OBJECTIVES))) {
            int current = QuestObjectives.current(view, objective);
            boolean done = current >= objective.getAmount();
            String suffix = "  " + current + "/" + objective.getAmount();
            String prefix = done ? "✔ " : "➜ ";
            lore.line(
                    LoreSegment.of(prefix, done ? MenuColor.DONE : MenuColor.ACTIVE),
                    LoreSegment.of(QuestMenuTexts.fit(objective.getTitle(), prefix + suffix, LoreBuilder.WIDTH),
                            done ? MenuColor.SECONDARY : MenuColor.TEXT),
                    LoreSegment.of(suffix, done ? MenuColor.DONE : MenuColor.SECONDARY));
        }
        if (objectives.size() > MAX_OBJECTIVES) {
            lore.text(QuestMenuTexts.MORE_OBJECTIVES.formatted(objectives.size() - MAX_OBJECTIVES));
        }
    }

    private static void appendCarried(LoreBuilder lore, QuestView view, NpcId npcId, Map<ObjectiveKey, Integer> carriedByObjective) {
        if (view.status() != QuestStatus.ACTIVE) {
            return;
        }
        List<DeliveryObjective> deliveries = deliveriesTo(view, npcId);
        if (deliveries.isEmpty()) {
            return;
        }
        lore.blank();
        for (DeliveryObjective objective : deliveries) {
            int remaining = objective.getAmount() - QuestObjectives.current(view, objective);
            int have = carriedByObjective.getOrDefault(objective.getKey(), 0);
            lore.text(QuestMenuTexts.CARRY.formatted(Math.min(have, remaining), remaining,
                    QuestMenuTexts.keyLabel(objective.item())), have > 0 ? MenuColor.DONE : MenuColor.LOCKED);
        }
    }

    private static void appendUnmetRequirements(LoreBuilder lore, QuestView view, Function<QuestId, String> questNames) {
        List<Requirement> unmet = unmetRequirements(view);
        if (unmet.isEmpty()) {
            return;
        }
        lore.blank();
        unmet.stream().limit(MAX_REQUIREMENTS).forEach(requirement -> lore.text(
                "✖ " + QuestObjectives.requirementLabel(requirement, view, questNames), MenuColor.ERROR));
    }

    private static List<Requirement> unmetRequirements(QuestView view) {
        return view.quest().requirements().stream()
                .filter(requirement -> !requirement.isMet(view.requirementContext()))
                .toList();
    }
}
