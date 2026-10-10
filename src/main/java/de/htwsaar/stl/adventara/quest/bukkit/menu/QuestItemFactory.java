package de.htwsaar.stl.adventara.quest.bukkit.menu;

import de.htwsaar.stl.adventara.GuiTextFormat;
import de.htwsaar.stl.adventara.quest.bukkit.menu.filter.QuestScopeFilter;
import de.htwsaar.stl.adventara.quest.bukkit.menu.filter.QuestStatusFilter;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestView;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.Reward;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockTagObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.StructureObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.EntityKillObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.QuestArea;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.RequirementContext;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.apache.commons.text.WordUtils;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class QuestItemFactory {

    private static final int MAX_DESCRIPTION_WIDTH = 30;
    private final QuestIconFactory questIconFactory;
    private final QuestDisplayNameResolver questDisplayNameResolver;

    public ItemStack createPreviousPageItem() {
        Material material = Material.RED_WOOL;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(
                Component.text("Previous Page", NamedTextColor.RED)
        );

        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createNextPageItem() {
        Material material = Material.GREEN_WOOL;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(
                Component.text("Next Page", NamedTextColor.GREEN)
        );

        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createFilterItem(QuestStatusFilter filter) {

        Material material = Material.DIAMOND_SWORD;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.addItemFlags
                (ItemFlag.values());

        meta.displayName(Component.text("Quest Filter", NamedTextColor.GOLD));

        List<Component> lore = new ArrayList<>();

        for (QuestStatusFilter currentFilter : QuestStatusFilter.values()) {

            boolean selected = filter == currentFilter;

            if (selected) {
                lore.add(Component.text(
                        "✓ " + filter.getDisplayName(),
                        NamedTextColor.GREEN));
                continue;
            }

            lore.add(Component.text("• " + currentFilter.getDisplayName(), NamedTextColor.GRAY));
        }

        lore.add(Component.text("Left click: forward", NamedTextColor.DARK_GRAY));
        lore.add(Component.text("Right click: backward", NamedTextColor.DARK_GRAY));

        item.setItemMeta(meta);
        item.lore(lore);
        return item;
    }

    public ItemStack createPageItem(int currentPage, int pageCount) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text(
                "Page " + currentPage + " / " + pageCount,
                NamedTextColor.GOLD
        ));

        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createScopeFilterItem(QuestScopeFilter filter) {
        ItemStack item = new ItemStack(Material.COMPASS);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text("Quest Scope", NamedTextColor.GOLD));

        List<Component> lore = new ArrayList<>();
        for (QuestScopeFilter currentFilter : QuestScopeFilter.values()) {
            boolean selected = filter == currentFilter;
            lore.add(Component.text(
                    (selected ? "✓ " : "• ") + currentFilter.getDisplayName(),
                    selected ? NamedTextColor.GREEN : NamedTextColor.GRAY
            ));
        }

        lore.add(Component.empty());
        lore.add(Component.text("Left click: forward", NamedTextColor.DARK_GRAY));
        lore.add(Component.text("Right click: backward", NamedTextColor.DARK_GRAY));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createQuestItem(QuestView questView) {
        String questName = questView.quest().getName();
        QuestStatus status = questView.status();

        ItemStack stack = new ItemStack(questIconFactory.iconFor(questView.quest()));
        ItemMeta meta = stack.getItemMeta();
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

        if (status == QuestStatus.COMPLETED) {
            meta.setEnchantmentGlintOverride(true);
        }

        NamedTextColor titleColor = switch (status) {
            case COMPLETED -> NamedTextColor.GREEN;
            case READY -> NamedTextColor.YELLOW;
            case ACTIVE -> NamedTextColor.AQUA;
            case LOCKED -> NamedTextColor.DARK_GRAY;
            case UNLOCKED -> NamedTextColor.WHITE;
        };

        meta.displayName(Component.text(questName, titleColor));
        meta.lore(setDescription(questView));

        stack.setItemMeta(meta);

        return stack;
    }

    private List<Component> setDescription(QuestView questView) {
        QuestStatus status = questView.status();
        Quest quest = questView.quest();

        List<Component> lore = new ArrayList<>();

        NamedTextColor statusColor = getStatusColor(status);

        lore.add(getQuestTypeText(quest));
        lore.add(getQuestStatusText(status, statusColor));

        lore.add(Component.empty());

        lore.addAll(getDescriptionText(quest));

        lore.add(Component.empty());

        lore.addAll(getObjectivesText(questView));

        lore.add(Component.empty());

        lore.addAll(getRewardsText(questView));

        lore.addAll(getRequirementText(questView));

        return lore;
    }

    private NamedTextColor getStatusColor(QuestStatus status) {
        return switch (status) {
            case COMPLETED -> NamedTextColor.GREEN;
            case READY -> NamedTextColor.YELLOW;
            case ACTIVE -> NamedTextColor.AQUA;
            case LOCKED -> NamedTextColor.DARK_GRAY;
            case UNLOCKED -> NamedTextColor.WHITE;
        };
    }

    private Component getQuestTypeText(Quest quest) {
        return Component.text("Type: ", NamedTextColor.GOLD)
                .append(Component.text(
                        upperCaseFirstLetter(quest.getQuestType().toString()),
                        NamedTextColor.GRAY));
    }

    private Component getQuestStatusText(QuestStatus status, NamedTextColor statusColor) {
        return Component.text("Status: ", NamedTextColor.GOLD)
                .append(Component.text(
                        upperCaseFirstLetter(status.toString()),
                        statusColor));
    }

    private List<Component> getDescriptionText(Quest quest) {
        List<Component> description = new ArrayList<>();

        description.add(Component.text("Description:", NamedTextColor.GOLD));

        String wrapped = WordUtils.wrap(
                quest.getDescription(),
                MAX_DESCRIPTION_WIDTH
        );

        for (String line : wrapped.split("\\R")) {
            description.add(
                    Component.text(line, NamedTextColor.GRAY));
        }

        return description;
    }

    private List<Component> getObjectivesText(QuestView questView) {
        Quest quest = questView.quest();
        QuestStatus status = questView.status();
        Map<String, Integer> progress = questView.progress();
        List<Component> objectives = new ArrayList<>();

        objectives.add(Component.text("Objectives:", NamedTextColor.GOLD));

        for (Objective o : quest.getObjectives()) {
            int current = progress.getOrDefault(o.getKey(), 0);

            if (status == QuestStatus.COMPLETED || status == QuestStatus.READY) {
                current = o.getAmount();
            }

            addObjectiveHeader(objectives, o, current);

            if (o instanceof DeliveryObjective delivery) {
                addDeliveryObjectiveText(objectives, questViewNpcName(questView, delivery), delivery);
            } else if (o instanceof BlockTagObjective tagged) {
                addSourceTargetText(objectives, tagged.tag().namespacedKey());
            } else if (o instanceof StructureObjective structure) {
                objectives.add(Component.text("  Discover: ", NamedTextColor.GOLD)
                        .append(Component.text(GuiTextFormat.formatEnumName(structure.target().name()),
                                NamedTextColor.GRAY)));
            } else if (o instanceof BlockObjective blockObjective) {
                addSourceTargetText(objectives, blockObjective.target().namespacedKey());
            } else if (o instanceof EntityKillObjective entityObjective) {
                addSourceTargetText(objectives, entityObjective.target().namespacedKey());
                entityObjective.area().ifPresent(area -> addAreaText(objectives, area));
            }

            objectives.add(progressText(current, o.getAmount()));
        }

        return objectives;
    }

    private void addObjectiveHeader(List<Component> objectives, Objective objective, int current) {
        boolean completed = current >= objective.getAmount();
        objectives.add(Component.text(
                        completed ? "✔ " : "➜ ",
                        completed ? NamedTextColor.GREEN : NamedTextColor.YELLOW
                ).append(Component.text(objective.getTitle(), NamedTextColor.WHITE))
        );
    }

    /** Displays the concrete source without exposing Minecraft's namespace in ordinary labels. */
    private void addSourceTargetText(List<Component> objectives, String key) {
        String label = key.startsWith("minecraft:") ? key.substring("minecraft:".length()) : key;
        objectives.add(Component.text("  Target: ", NamedTextColor.GOLD)
                .append(Component.text(GuiTextFormat.formatEnumName(label), NamedTextColor.GRAY)));
    }

    private void addAreaText(List<Component> objectives, QuestArea area) {
        if (area.displayName().isPresent()) {
            objectives.add(Component.text("  Location: ", NamedTextColor.GOLD)
                    .append(Component.text(area.displayName().orElseThrow(), NamedTextColor.YELLOW)));
            return;
        }

        objectives.add(Component.text("  World: ", NamedTextColor.GOLD)
                .append(Component.text(area.worldName(), NamedTextColor.YELLOW)));
        objectives.add(Component.text("  Center: ", NamedTextColor.GOLD)
                .append(Component.text("X " + formatAreaNumber(area.centerX())
                        + ", Z " + formatAreaNumber(area.centerZ()), NamedTextColor.GRAY)));
        objectives.add(Component.text("  Radius: ", NamedTextColor.GOLD)
                .append(Component.text(formatAreaNumber(area.radius()) + " blocks",
                        NamedTextColor.GRAY)));
    }

    private String formatAreaNumber(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    private void addDeliveryObjectiveText(
            List<Component> objectives,
            String npcName,
            DeliveryObjective objective
    ) {
        String itemName = GuiTextFormat.formatEnumName(objective.item());

        objectives.add(Component.text("  Item: ", NamedTextColor.GOLD)
                .append(Component.text(itemName, NamedTextColor.GRAY)));
        objectives.add(Component.text("  Deliver to: ", NamedTextColor.GOLD)
                .append(Component.text(npcName, NamedTextColor.YELLOW)));
    }

    private Component progressText(int current, int required) {
        float percent = (float) current / required;
        NamedTextColor color;

        if (percent >= 1.0f) {
            color = NamedTextColor.GREEN;
        } else if (percent >= 0.5f) {
            color = NamedTextColor.YELLOW;
        } else {
            color = NamedTextColor.RED;
        }

        return Component.text("  Progress: ", NamedTextColor.GOLD)
                .append(Component.text(current + "/" + required, color));
    }

    /** Preserves the configured NPC name, including capitalization, for delivery objectives. */
    private String questViewNpcName(QuestView view, DeliveryObjective objective) {
        String npcId = objective.npc();

        return view.npcDisplayNames().getOrDefault(npcId, npcId);
    }

    private List<Component> getRewardsText(QuestView view) {
        List<Component> rewards = new ArrayList<>();
        Quest quest = view.quest();

        rewards.add(Component.text(
                quest.getRewards().size() == 1 ? "Reward:" : "Rewards:",
                NamedTextColor.GOLD));

        for (Reward reward : view.quest().getRewards()) {
            rewards.add(Component.text("★ ", NamedTextColor.GREEN)
                    .append(Component.text(
                            reward.getAmount() + " " +
                                    upperCaseFirstLetter(GuiTextFormat.formatEnumName(reward.getName().toString())),
                            NamedTextColor.GREEN)));
        }

        if (!quest.getRequirements().isEmpty()) {

            rewards.add(Component.empty());

            rewards.add(Component.text(
                    quest.getRequirements().size() == 1
                            ? "Requirement:"
                            : "Requirements:",
                    NamedTextColor.GOLD));
        }

        return rewards;
    }

    private List<Component> getRequirementText(QuestView view) {
        List<Component> requirements = new ArrayList<>();
        Quest quest = view.quest();
        RequirementContext context = view.requirementContext();

        for (Requirement requirement : quest.getRequirements()) {

            if (requirement instanceof TalkToNpcRequirement) {
                continue;
            }

            boolean completed = requirement.isMet(context);

            requirements.add(
                    Component.text(
                            completed ? "✔ " : "✘ ",
                            completed ? NamedTextColor.GREEN : NamedTextColor.RED
                    ).append(Component.text(
                            questDisplayNameResolver.resolveRequirement(requirement),
                            NamedTextColor.WHITE
                    ))
            );
        }

        // TALK_TO_NPC always at the bottom!
        quest.getRequirements().stream()
                .filter(TalkToNpcRequirement.class::isInstance)
                .map(TalkToNpcRequirement.class::cast)
                .findFirst()
                .ifPresent(requirement -> {
                    String npcName = view.npcDisplayNames().getOrDefault(requirement.npc(), requirement.npc());

                    requirements.add(
                            Component.text("✦ ", NamedTextColor.GOLD)
                                    .append(Component.text("Talk to ", NamedTextColor.GRAY))
                                    .append(Component.text(npcName, NamedTextColor.YELLOW))
                                    .append(Component.text(", to unlock this quest.", NamedTextColor.GRAY))
                    );
                });

        return requirements;
    }


    private String upperCaseFirstLetter(String str) {
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }
}
