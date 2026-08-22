package de.htwsaar.stl.questplugin.minecraft.menu;

import de.htwsaar.stl.questplugin.minecraft.menu.filter.QuestStatusFilter;
import de.htwsaar.stl.questplugin.minecraft.menu.view.QuestView;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.model.Reward;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import net.kyori.adventure.text.format.NamedTextColor;
import org.apache.commons.text.WordUtils;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class QuestItemFactory {

    private static final int MAX_DESCRIPTION_WIDTH = 30;

    public ItemStack createPreviousPageItem() {
        Material material = Material.RED_WOOL;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(
                net.kyori.adventure.text.Component.text("Previous Page", NamedTextColor.RED)
        );

        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createNextPageItem() {
        Material material = Material.GREEN_WOOL;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(
                net.kyori.adventure.text.Component.text("Next Page", NamedTextColor.GREEN)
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

        meta.displayName(net.kyori.adventure.text.Component.text("Quest Filter", NamedTextColor.GOLD));

        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();

        for (QuestStatusFilter currentFilter : QuestStatusFilter.values()) {

            boolean selected = filter == currentFilter;

            if (selected) {
                lore.add(net.kyori.adventure.text.Component.text(
                        "✓ " + filter.getDisplayName(),
                        NamedTextColor.GREEN));
                continue;
            }

            lore.add(net.kyori.adventure.text.Component.text("• " + currentFilter.getDisplayName(), NamedTextColor.GRAY));
        }

        lore.add(net.kyori.adventure.text.Component.text("Left click: forward", NamedTextColor.DARK_GRAY));
        lore.add(net.kyori.adventure.text.Component.text("Right click: backward", NamedTextColor.DARK_GRAY));

        item.setItemMeta(meta);
        item.lore(lore);
        return item;
    }

    public ItemStack createQuestItem(QuestView questView) {
        String questName = questView.quest().getName();
        QuestStatus status = questView.status();

        ItemStack stack = new ItemStack(Material.ZOMBIE_HEAD);
        ItemMeta meta = stack.getItemMeta();

        NamedTextColor titleColor = switch (status) {
            case COMPLETED -> NamedTextColor.GREEN;
            case READY -> NamedTextColor.YELLOW;
            case ACTIVE -> NamedTextColor.AQUA;
            case LOCKED -> NamedTextColor.DARK_GRAY;
            case UNLOCKED -> NamedTextColor.WHITE;
        };

        meta.displayName(net.kyori.adventure.text.Component.text(questName, titleColor));
        meta.lore(setDescription(questView));

        stack.setItemMeta(meta);

        return stack;
    }

    private List<net.kyori.adventure.text.Component> setDescription(QuestView questView) {
        QuestStatus status = questView.status();
        Quest quest = questView.quest();
        Map<String, Integer> progress = questView.progress();

        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();

        NamedTextColor statusColor = getStatusColor(status);

        lore.add(getQuestTypeText(quest));
        lore.add(getQuestStatusText(status, statusColor));

        lore.add(net.kyori.adventure.text.Component.empty());

        lore.addAll(getDescriptionText(quest));

        lore.add(net.kyori.adventure.text.Component.empty());

        lore.addAll(getObjectivesText(quest, status, progress));

        lore.add(net.kyori.adventure.text.Component.empty());

        lore.addAll(getRewardsText(questView));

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

    private net.kyori.adventure.text.Component getQuestTypeText(Quest quest) {
        return net.kyori.adventure.text.Component.text("Type: ", NamedTextColor.GOLD)
                .append(net.kyori.adventure.text.Component.text(
                        upperCaseFirstLetter(quest.getQuestType().toString()),
                        NamedTextColor.GRAY));
    }

    private net.kyori.adventure.text.Component getQuestStatusText(QuestStatus status, NamedTextColor statusColor) {
        return net.kyori.adventure.text.Component.text("Status: ", NamedTextColor.GOLD)
                .append(net.kyori.adventure.text.Component.text(
                        upperCaseFirstLetter(status.toString()),
                        statusColor));
    }

    private List<net.kyori.adventure.text.Component> getDescriptionText(Quest quest) {
        List<net.kyori.adventure.text.Component> description = new ArrayList<>();

        description.add(net.kyori.adventure.text.Component.text("Description:", NamedTextColor.GOLD));

        String wrapped = WordUtils.wrap(
                quest.getDescription(),
                MAX_DESCRIPTION_WIDTH
        );

        for (String line : wrapped.split("\\R")) {
            description.add(
                    net.kyori.adventure.text.Component.text(line, NamedTextColor.GRAY));
        }

        return description;
    }

    private List<net.kyori.adventure.text.Component> getObjectivesText(Quest quest, QuestStatus status, Map<String, Integer> progress) {
        List<net.kyori.adventure.text.Component> objectives = new ArrayList<>();

        objectives.add(net.kyori.adventure.text.Component.text("Objectives:", NamedTextColor.GOLD));

        for (Objective o : quest.getObjectives()) {

            int current = progress.getOrDefault(o.getTitle(), 0);

            if (status == QuestStatus.COMPLETED || status == QuestStatus.READY) {
                current = o.getAmount();
            }

            float percent = (float) current / o.getAmount();

            NamedTextColor progressColor;

            if (percent >= 1.0f) {
                progressColor = NamedTextColor.GREEN;
            } else if (percent >= 0.5f) {
                progressColor = NamedTextColor.YELLOW;
            } else {
                progressColor = NamedTextColor.RED;
            }

            // Objective is done when: COMPLETED or READY or currentProgress >= requiredProgress
            boolean objectiveCompleted = status == QuestStatus.COMPLETED || status == QuestStatus.READY || current >= o.getAmount();

            objectives.add(net.kyori.adventure.text.Component.text(
                            objectiveCompleted ? "✔ " : "➜ ",
                            objectiveCompleted ? NamedTextColor.GREEN : NamedTextColor.YELLOW
                    ).append(net.kyori.adventure.text.Component.text(o.getTitle(), NamedTextColor.WHITE))
            );

            objectives.add(net.kyori.adventure.text.Component.text("  Target: ", NamedTextColor.GOLD)
                    .append(net.kyori.adventure.text.Component.text(
                            upperCaseFirstLetter(o.getTarget().toString()),
                            NamedTextColor.GRAY)));

            objectives.add(net.kyori.adventure.text.Component.text("  Progress: ", NamedTextColor.GOLD)
                    .append(net.kyori.adventure.text.Component.text(
                            current + "/" + o.getAmount(),
                            progressColor)));
        }

        return objectives;
    }

    private List<net.kyori.adventure.text.Component> getRewardsText(QuestView view) {
        List<net.kyori.adventure.text.Component> rewards = new ArrayList<>();
        Quest quest = view.quest();

        rewards.add(net.kyori.adventure.text.Component.text(
                quest.getRewards().size() == 1 ? "Reward:" : "Rewards:",
                NamedTextColor.GOLD));

        for (Reward reward : view.quest().getRewards()) {
            rewards.add(net.kyori.adventure.text.Component.text("★ ", NamedTextColor.GREEN)
                    .append(net.kyori.adventure.text.Component.text(
                            reward.getAmount() + " " +
                                    upperCaseFirstLetter(reward.getName().toString()),
                            NamedTextColor.GREEN)));
        }

        if (!quest.getRequirements().isEmpty()) {

            rewards.add(net.kyori.adventure.text.Component.empty());

            rewards.add(net.kyori.adventure.text.Component.text(
                    quest.getRequirements().size() == 1
                            ? "Requirement:"
                            : "Requirements:",
                    NamedTextColor.GOLD));

            for (Requirement requirement : quest.getRequirements()) {

                boolean hasQuest = requirement.getQuest() != null;
                boolean hasSkill = requirement.getSkill() != null;

                boolean questCompleted = !hasQuest
                        || view.completedQuests().contains(requirement.getQuest());

                boolean skillCompleted = !hasSkill
                        || view.skillLevels().getOrDefault(requirement.getSkill(), 0) >= requirement.getLevel();

                boolean completed = questCompleted && skillCompleted;

                rewards.add(
                        net.kyori.adventure.text.Component.text(
                                completed ? "✔ " : "✘ ",
                                completed ? NamedTextColor.GREEN : NamedTextColor.RED
                        ).append(
                                net.kyori.adventure.text.Component.text(requirement.getDisplayName(), NamedTextColor.WHITE)
                        )
                );
            }
        }

        return rewards;
    }

    private String upperCaseFirstLetter(String str) {
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }
}