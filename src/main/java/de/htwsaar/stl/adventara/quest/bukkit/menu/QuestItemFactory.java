package de.htwsaar.stl.adventara.quest.bukkit.menu;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidancePresentation;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignGuidanceTextLayout;
import de.htwsaar.stl.adventara.bukkit.gui.Page;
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
import java.util.Optional;

@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class QuestItemFactory {

    private static final int MAX_DESCRIPTION_WIDTH = 30;
    private static final int MAX_GUIDANCE_PREVIEW_WIDTH = 34;
    private static final int MAX_GUIDANCE_PREVIEW_LINES = 2;
    private static final int GUIDANCE_DETAIL_LINE_WIDTH = 38;
    private final QuestIconFactory questIconFactory;
    private final QuestDisplayNameResolver questDisplayNameResolver;
    private final CampaignGuidanceTextLayout guidanceTextLayout =
            new CampaignGuidanceTextLayout();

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

    public ItemStack createGuidancePreviewItem(CampaignGuidancePresentation guidance) {
        ItemStack item = new ItemStack(Material.BOOK);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(
                "Tracked campaign · " + guidance.heading(), NamedTextColor.GOLD));

        List<Component> lore = new ArrayList<>();
        if (!guidance.orderedSteps().isEmpty()) {
            List<String> wrapped = guidanceTextLayout.wrap(
                    guidance, MAX_GUIDANCE_PREVIEW_WIDTH);
            lore.add(Component.text("Hints:", NamedTextColor.GOLD));
            int lineLimit = Math.min(wrapped.size(), MAX_GUIDANCE_PREVIEW_LINES);
            for (int index = 0; index < lineLimit; index++) {
                String line = wrapped.get(index);
                if (index == lineLimit - 1 && wrapped.size() > lineLimit) {
                    line = line + " …";
                }
                lore.add(Component.text(line, NamedTextColor.AQUA));
            }
            lore.add(Component.text("Left click to view all " + guidance.orderedSteps().size()
                    + " step(s).", NamedTextColor.YELLOW));
        } else {
            List<String> statusLines = guidanceTextLayout.wrap(
                    new CampaignGuidancePresentation(
                            guidance.heading(), guidance.statusText(), Optional.empty(), List.of()),
                    MAX_GUIDANCE_PREVIEW_WIDTH);
            int lineLimit = Math.min(statusLines.size(), MAX_GUIDANCE_PREVIEW_LINES);
            for (int index = 0; index < lineLimit; index++) {
                String line = statusLines.get(index);
                if (index == lineLimit - 1 && statusLines.size() > lineLimit) {
                    line = line + " …";
                }
                lore.add(Component.text(line, NamedTextColor.GRAY));
            }
        }

        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createGuidanceDetailsItem(
            CampaignGuidancePresentation guidance,
            Page<String> page
    ) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(
                "Tracked campaign · " + guidance.heading() + " · Page "
                        + (page.currentPage() + 1) + "/" + (page.maxPage() + 1),
                NamedTextColor.GOLD));
        List<Component> lore = new ArrayList<>();
        lore.addAll(wrappedLines(guidance.statusText(), NamedTextColor.GRAY,
                GUIDANCE_DETAIL_LINE_WIDTH));
        lore.add(Component.empty());
        lore.add(Component.text("Hints:", NamedTextColor.GOLD));
        page.entries().forEach(line -> lore.add(Component.text(line, NamedTextColor.AQUA)));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createGuidanceNavigationItem(boolean next) {
        NamedTextColor color = next ? NamedTextColor.GREEN : NamedTextColor.RED;
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(next ? "Next guidance page" : "Previous guidance page",
                color));
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createGuidanceBackItem() {
        ItemStack item = new ItemStack(Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Back to Quest Journal", NamedTextColor.YELLOW));
        item.setItemMeta(meta);
        return item;
    }

    private List<Component> wrappedLines(String text, NamedTextColor color, int width) {
        return guidanceTextLayout.wrap(new CampaignGuidancePresentation(
                        "", text, Optional.empty(), List.of()), width).stream()
                .<Component>map(line -> Component.text(line, color))
                .toList();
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

        questView.journalActionText().ifPresent(action ->
                lore.addAll(hintLines(action)));

        lore.add(Component.empty());

        lore.addAll(getDescriptionText(quest));

        lore.add(Component.empty());

        lore.addAll(getObjectivesText(questView));

        lore.add(Component.empty());

        lore.addAll(getRewardsText(questView));

        List<Component> requirements = getRequirementText(questView);
        if (!requirements.isEmpty()) {
            lore.add(Component.empty());
            lore.add(Component.text("Requirements:", NamedTextColor.GOLD));
            lore.addAll(requirements);
        }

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
                MAX_DESCRIPTION_WIDTH,
                "\n",
                true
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
        String wrappedName = WordUtils.wrap(
                npcName, MAX_DESCRIPTION_WIDTH, "\n", true);
        String[] nameLines = wrappedName.split("\\R");
        objectives.add(Component.text("  Deliver to: ", NamedTextColor.GOLD)
                .append(Component.text(nameLines[0], NamedTextColor.YELLOW)));
        for (int lineIndex = 1; lineIndex < nameLines.length; lineIndex++) {
            objectives.add(Component.text("    " + nameLines[lineIndex], NamedTextColor.YELLOW));
        }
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

        // Keep the NPC prerequisite visible after unlocking, below the other requirements.
        quest.getRequirements().stream()
                .filter(TalkToNpcRequirement.class::isInstance)
                .map(TalkToNpcRequirement.class::cast)
                .findFirst()
                .ifPresent(requirement -> {
                    String npcName = view.npcDisplayNames().getOrDefault(
                            requirement.npc(), requirement.npc());
                    String npcRequirement = "✦ Talk to " + npcName + " to unlock this quest.";
                    requirements.addAll(wrappedLines(
                            npcRequirement, NamedTextColor.GRAY, MAX_DESCRIPTION_WIDTH));
                });

        return requirements;
    }


    /** Highlights actionable advice while keeping wrapped continuation lines readable. */
    private List<Component> hintLines(String message) {
        List<Component> lines = new ArrayList<>();
        String wrapped = WordUtils.wrap("Hint: " + message, MAX_DESCRIPTION_WIDTH, "\n", true);
        String[] paragraphs = wrapped.split("\\R");
        lines.add(Component.text("Hint: ", NamedTextColor.GOLD)
                .append(Component.text(paragraphs[0].substring("Hint: ".length()),
                        NamedTextColor.AQUA)));
        for (int index = 1; index < paragraphs.length; index++) {
            lines.add(Component.text(paragraphs[index], NamedTextColor.AQUA));
        }
        return lines;
    }

    private String upperCaseFirstLetter(String str) {
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }
}
