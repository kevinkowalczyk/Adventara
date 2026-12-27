package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.GuiTextFormat;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignSummary;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetail.ObjectiveEntry;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetail.RequirementEntry;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetail.RewardEntry;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestView;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EncounterObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** Builds the platform-free quest detail view. */
public final class QuestDetailModel {

    static final String LOGS_TAG = "minecraft:logs";
    static final String DELIVERY_ICON = "minecraft:chest";
    static final String CRAFT_FALLBACK_ICON = "minecraft:crafting_table";
    static final String TALK_ICON = "minecraft:writable_book";
    static final String STRUCTURE_ICON = "minecraft:filled_map";
    static final String ENCOUNTER_ICON = "minecraft:iron_sword";
    static final String VISIT_ICON = "minecraft:compass";
    static final String KILL_FALLBACK_ICON = "minecraft:iron_sword";
    static final String BLOCK_FALLBACK_ICON = "minecraft:grass_block";
    static final String XP_ICON = "minecraft:experience_bottle";
    static final String COIN_ICON = "minecraft:gold_nugget";
    static final String UNKNOWN_ITEM_ICON = "minecraft:paper";

    private QuestDetailModel() {
    }

    /**
     * @param campaign the campaign the quest belongs to, if any
     * @param sidebar whether the quest is on the sidebar, pinned or through the tracked story
     * @param questNames resolves quest ids in requirements to names
     * @param npcId the NPC whose menu shows the quest; there a locked quest whose requirements
     *              are all met can be accepted in one click
     * @param rewardItems resolves item reward ids to their {@code rewards.yml} definition
     */
    public static QuestDetail of(
            QuestView view,
            Optional<CampaignSummary> campaign,
            SidebarPresence sidebar,
            Function<QuestId, String> questNames,
            Optional<NpcId> npcId,
            Function<String, Optional<RewardItem>> rewardItems
    ) {
        boolean unlockableHere = npcId.isPresent() && view.quest().requirements().stream()
                .allMatch(requirement -> requirement.isMet(view.requirementContext()));
        String description = view.quest().description() == null ? "" : view.quest().description();
        return new QuestDetail(
                view.quest().id(),
                view.quest().name(),
                QuestMenuTexts.style(view.status()),
                QuestMenuTexts.statusLabel(view.status()),
                new LoreBuilder().text(description).build(),
                campaign,
                view.quest().objectives().stream().map(objective -> objective(view, objective)).toList(),
                view.quest().rewards().stream().map(reward -> reward(reward, rewardItems)).toList(),
                view.quest().requirements().stream()
                        .map(requirement -> new RequirementEntry(
                                QuestObjectives.requirementLabel(requirement, view, questNames),
                                // Requirements only gate unlocking; afterwards a talk requirement
                                // would look unmet outside the NPC's menu.
                                view.status() != QuestStatus.LOCKED
                                        || requirement.isMet(view.requirementContext())))
                        .toList(),
                primaryAction(view.status(), sidebar, unlockableHere),
                sidebar);
    }

    /** The main button for the status; completed and (elsewhere) locked quests have none. */
    static Optional<QuestCardAction> primaryAction(
            QuestStatus status, SidebarPresence sidebar, boolean unlockableHere) {
        return switch (status) {
            case LOCKED -> unlockableHere ? Optional.of(QuestCardAction.ACCEPT) : Optional.empty();
            case UNLOCKED -> Optional.of(QuestCardAction.ACCEPT);
            case READY -> Optional.of(QuestCardAction.CLAIM);
            case ACTIVE -> switch (sidebar) {
                case STORY -> Optional.empty();
                case PINNED -> Optional.of(QuestCardAction.UNTRACK);
                case HIDDEN -> Optional.of(QuestCardAction.TRACK);
            };
            case COMPLETED -> Optional.empty();
        };
    }

    static ObjectiveEntry objective(QuestView view, Objective objective) {
        int current = QuestObjectives.current(view, objective);
        List<String> details = new ArrayList<>();
        String icon;
        String fallback;
        switch (objective) {
            case BlockObjective block -> {
                icon = block.target().namespacedKey();
                fallback = BLOCK_FALLBACK_ICON;
                details.add("Target: " + QuestMenuTexts.keyLabel(icon));
            }
            case BlockTagObjective tagged -> {
                icon = tagIcon(tagged.tag().namespacedKey());
                fallback = BLOCK_FALLBACK_ICON;
                details.add("Target: any " + QuestMenuTexts.keyLabel(tagged.tag().namespacedKey()));
            }
            case EntityKillObjective kill -> {
                icon = kill.target().namespacedKey() + "_spawn_egg";
                fallback = KILL_FALLBACK_ICON;
                details.add("Target: " + QuestMenuTexts.keyLabel(kill.target().namespacedKey()));
                kill.area().ifPresent(area -> details.addAll(areaLines(area)));
            }
            case StructureObjective structure -> {
                icon = STRUCTURE_ICON;
                fallback = STRUCTURE_ICON;
                details.add("Discover: " + QuestMenuTexts.keyLabel(structure.target().name()));
            }
            case DeliveryObjective delivery -> {
                icon = DELIVERY_ICON;
                fallback = DELIVERY_ICON;
                details.add("Deliver: " + delivery.getAmount() + " " + QuestMenuTexts.keyLabel(delivery.item()));
                details.add("To: " + view.npcDisplayNames().getOrDefault(delivery.npcId(), delivery.npcId().value()));
            }
            case EncounterObjective encounter -> {
                icon = ENCOUNTER_ICON;
                fallback = ENCOUNTER_ICON;
                details.add("Encounter: " + QuestMenuTexts.keyLabel(encounter.encounterId().value()));
            }
            case VisitLocationObjective visit -> {
                icon = VISIT_ICON;
                fallback = VISIT_ICON;
                details.addAll(areaLines(visit.area()));
            }
            case TalkToNpcObjective talk -> {
                icon = TALK_ICON;
                fallback = TALK_ICON;
                details.add("Talk to: " + view.npcDisplayNames().getOrDefault(talk.npcId(), talk.npcId().value()));
            }
            case CraftItemObjective craft -> {
                icon = craft.item().namespacedKey();
                fallback = CRAFT_FALLBACK_ICON;
                details.add("Craft: " + craft.getAmount() + " " + QuestMenuTexts.keyLabel(icon));
            }
        }
        return new ObjectiveEntry(icon, fallback, objective.getTitle(), details, current, objective.getAmount());
    }

    /** "minecraft:logs" shows an oak log; plural ore tags such as "coal_ores" show one ore. */
    static String tagIcon(String tag) {
        if (tag.equals(LOGS_TAG)) {
            return "minecraft:oak_log";
        }
        return tag.endsWith("s") ? tag.substring(0, tag.length() - 1) : tag;
    }

    static RewardEntry reward(Reward reward, Function<String, Optional<RewardItem>> rewardItems) {
        int amount = reward.amount();
        return switch (reward) {
            case BuiltInReward builtIn -> switch (builtIn.type()) {
                case MONEY -> new RewardEntry(COIN_ICON, amount, amount + " Coins", false);
                case SKILL_XP_MINING -> skillXp(amount, "Mining");
                case SKILL_XP_WOODCUTTING -> skillXp(amount, "Woodcutting");
                case SKILL_XP_COMBAT -> skillXp(amount, "Combat");
                case SKILL_XP_FARMING -> skillXp(amount, "Farming");
            };
            case ItemReward item -> rewardItems.apply(item.itemId())
                    .map(definition -> item(definition, amount))
                    .orElseGet(() -> new RewardEntry(UNKNOWN_ITEM_ICON, amount, amount + " " + item.itemId(), false));
        };
    }

    /** A single named item shows only its name, e.g. "Excalibur"; enchanted items glint. */
    private static RewardEntry item(RewardItem definition, int amount) {
        String key = definition.item().namespacedKey();
        String name = definition.displayName()
                .orElseGet(() -> GuiTextFormat.formatEnumName(key.substring(key.indexOf(':') + 1)));
        String label = amount == 1 && definition.displayName().isPresent() ? name : amount + " " + name;
        return new RewardEntry(key, amount, label, !definition.enchantments().isEmpty());
    }

    private static RewardEntry skillXp(int amount, String skill) {
        return new RewardEntry(XP_ICON, amount, amount + " " + skill + " XP", false);
    }

    private static List<String> areaLines(QuestArea area) {
        if (area.displayName().isPresent()) {
            return List.of("Location: " + area.displayName().orElseThrow());
        }
        return List.of(
                "Near X " + number(area.centerX()) + ", Z " + number(area.centerZ())
                        + " (" + number(area.radius()) + " blocks)",
                "World: " + area.worldName());
    }

    private static String number(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
