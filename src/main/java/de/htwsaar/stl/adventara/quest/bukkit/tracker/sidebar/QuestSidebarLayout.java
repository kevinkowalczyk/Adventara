package de.htwsaar.stl.adventara.quest.bukkit.tracker.sidebar;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/** Builds the ordered sidebar view within its fixed line budget. */
public final class QuestSidebarLayout {

    private static final Component SEPARATOR = Component.text("────────────", NamedTextColor.DARK_GRAY);
    private static final int GUIDANCE_LIMIT = 32;

    private QuestSidebarLayout() {
    }

    public static List<Component> build(
            Optional<Header> header,
            List<SidebarQuest> automaticQuests,
            List<SidebarQuest> pinnedQuests,
            int maxLines
    ) {
        Objects.requireNonNull(header, "header");
        Objects.requireNonNull(automaticQuests, "automaticQuests");
        Objects.requireNonNull(pinnedQuests, "pinnedQuests");
        if (maxLines <= 0) {
            return List.of();
        }

        List<Component> lines = new ArrayList<>();
        int priorityLimit = Math.max(0, maxLines - manualReserve(header, automaticQuests, pinnedQuests));
        appendHeader(header, lines, priorityLimit);
        appendAutomaticQuests(automaticQuests, lines, priorityLimit);
        appendPinnedQuests(pinnedQuests, lines, maxLines);
        return List.copyOf(lines);
    }

    private static int manualReserve(
            Optional<Header> header,
            List<SidebarQuest> automaticQuests,
            List<SidebarQuest> pinnedQuests
    ) {
        if (pinnedQuests.isEmpty()) {
            return 0;
        }
        // Keep space for the manual section divider and a hint when one or more pins are hidden.
        return headerHasContent(header) || !automaticQuests.isEmpty() ? 2 : 1;
    }

    private static void appendHeader(
            Optional<Header> header,
            List<Component> lines,
            int lineLimit
    ) {
        if (header.isEmpty()) {
            return;
        }
        Header value = header.get();
        value.campaignName().ifPresent(name -> addIfRoom(
                lines, lineLimit, Component.text("✦ " + name, NamedTextColor.GOLD)));
        value.guidanceStep().ifPresent(step -> addIfRoom(lines, lineLimit,
                Component.text("★ " + truncate(step, GUIDANCE_LIMIT), NamedTextColor.AQUA)));
        value.wayfindingLine().ifPresent(line -> addIfRoom(lines, lineLimit,
                Component.text(line, NamedTextColor.GRAY)));
    }

    private static void appendAutomaticQuests(
            List<SidebarQuest> quests,
            List<Component> lines,
            int lineLimit
    ) {
        if (quests.isEmpty()) {
            return;
        }
        int remaining = lineLimit - lines.size();
        if (remaining <= 0) {
            return;
        }
        if (remaining == 1) {
            if (quests.size() == 1) {
                lines.add(questHeading(quests.getFirst(), true));
            } else {
                lines.add(Component.text(quests.size() + " active campaign quests",
                        NamedTextColor.GRAY));
            }
            return;
        }
        lines.add(SEPARATOR);

        int available = lineLimit - lines.size();
        int headingCount = Math.min(quests.size(), available);
        boolean hasMoreQuests = headingCount < quests.size();
        if (hasMoreQuests) {
            headingCount = Math.max(0, available - 1);
        }
        for (int index = 0; index < headingCount; index++) {
            lines.add(questHeading(quests.get(index), true));
        }
        if (hasMoreQuests) {
            lines.add(Component.text("+" + (quests.size() - headingCount) + " more quests",
                    NamedTextColor.GRAY));
            return;
        }

        appendAutomaticObjectives(quests, lines, lineLimit);
    }

    private static void appendAutomaticObjectives(
            List<SidebarQuest> quests,
            List<Component> lines,
            int lineLimit
    ) {
        int totalObjectives = quests.stream().mapToInt(quest -> quest.objectives().size()).sum();
        int available = lineLimit - lines.size();
        if (totalObjectives <= available) {
            appendObjectivesByQuestOrder(quests, lines, totalObjectives);
            return;
        }

        int visibleObjectives = Math.max(0, available - 1);
        appendObjectivesRoundRobin(quests, lines, visibleObjectives);
        int hiddenObjectives = totalObjectives - visibleObjectives;
        if (lines.size() < lineLimit) {
            lines.add(Component.text("+" + hiddenObjectives + " more goals", NamedTextColor.GRAY));
        }
    }

    private static void appendObjectivesByQuestOrder(
            List<SidebarQuest> quests,
            List<Component> lines,
            int count
    ) {
        int remaining = count;
        for (SidebarQuest quest : quests) {
            for (SidebarObjective objective : quest.objectives()) {
                if (remaining == 0) {
                    return;
                }
                lines.add(objectiveLine(objective));
                remaining--;
            }
        }
    }

    private static void appendObjectivesRoundRobin(
            List<SidebarQuest> quests,
            List<Component> lines,
            int count
    ) {
        int remaining = count;
        int objectiveIndex = 0;
        while (remaining > 0) {
            for (SidebarQuest quest : quests) {
                if (objectiveIndex < quest.objectives().size()) {
                    lines.add(objectiveLine(quest.objectives().get(objectiveIndex)));
                    remaining--;
                    if (remaining == 0) {
                        return;
                    }
                }
            }
            objectiveIndex++;
        }
    }

    private static void appendPinnedQuests(
            List<SidebarQuest> quests,
            List<Component> lines,
            int maxLines
    ) {
        if (quests.isEmpty()) {
            return;
        }

        int dividerLines = lines.isEmpty() ? 0 : 1;
        int requiredLines = dividerLines + pinnedLines(quests);
        if (lines.size() + requiredLines <= maxLines) {
            if (dividerLines == 1) {
                lines.add(SEPARATOR);
            }
            appendPinnedQuestGroups(quests, lines, maxLines);
            return;
        }

        int manualLimit = maxLines - 1;
        if (!lines.isEmpty() && lines.size() < manualLimit) {
            lines.add(SEPARATOR);
        }
        int hiddenQuests = appendPinnedQuestGroups(quests, lines, manualLimit);
        if (hiddenQuests == 0) {
            return;
        }

        lines.add(Component.text(hiddenPinHint(hiddenQuests), NamedTextColor.GRAY));
    }

    /** @return the number of quests which did not receive a heading line */
    private static int appendPinnedQuestGroups(
            List<SidebarQuest> quests,
            List<Component> lines,
            int lineLimit
    ) {
        for (int index = 0; index < quests.size(); index++) {
            SidebarQuest quest = quests.get(index);
            int minimumQuestLines = quest.objectives().isEmpty() ? 1 : 2;
            int requiredLines = minimumQuestLines + (index == 0 ? 0 : 1);
            if (lineLimit - lines.size() < requiredLines) {
                return quests.size() - index;
            }
            if (index > 0) {
                lines.add(Component.empty());
            }
            int available = lineLimit - lines.size();

            lines.add(questHeading(quest, false));
            int availableObjectives = lineLimit - lines.size();
            int objectiveCount = quest.objectives().size();
            if (objectiveCount <= availableObjectives) {
                quest.objectives().forEach(objective -> lines.add(objectiveLine(objective)));
                continue;
            }

            if (availableObjectives > 0) {
                int visibleObjectives = Math.max(0, availableObjectives - 1);
                for (int objectiveIndex = 0; objectiveIndex < visibleObjectives; objectiveIndex++) {
                    lines.add(objectiveLine(quest.objectives().get(objectiveIndex)));
                }
                lines.add(Component.text("+" + (objectiveCount - visibleObjectives) + " more",
                        NamedTextColor.GRAY));
            }
            return quests.size() - index - 1;
        }
        return 0;
    }

    private static Component questHeading(SidebarQuest quest, boolean automatic) {
        NamedTextColor color = automatic ? NamedTextColor.AQUA : NamedTextColor.GOLD;
        return Component.text("▶ ", color).append(Component.text(quest.name(), NamedTextColor.YELLOW));
    }

    private static Component objectiveLine(SidebarObjective objective) {
        boolean complete = objective.current() >= objective.required();
        return Component.text(complete ? "✔ " : "▸ ",
                        complete ? NamedTextColor.GREEN : NamedTextColor.GRAY)
                .append(Component.text(objective.title(), NamedTextColor.WHITE))
                .append(Component.text(" (", NamedTextColor.DARK_GRAY))
                .append(Component.text(objective.current(),
                        complete ? NamedTextColor.GREEN : NamedTextColor.YELLOW))
                .append(Component.text("/", NamedTextColor.GRAY))
                .append(Component.text(objective.required(),
                        complete ? NamedTextColor.GREEN : NamedTextColor.WHITE))
                .append(Component.text(")", NamedTextColor.DARK_GRAY));
    }

    private static int pinnedLines(List<SidebarQuest> quests) {
        int questLines = quests.stream().mapToInt(QuestSidebarLayout::lineCount).sum();
        return questLines + Math.max(0, quests.size() - 1);
    }

    private static int lineCount(SidebarQuest quest) {
        return 1 + quest.objectives().size();
    }

    private static boolean headerHasContent(Optional<Header> header) {
        return header.map(value -> value.campaignName().isPresent()
                || value.guidanceStep().isPresent()
                || value.wayfindingLine().isPresent()).orElse(false);
    }

    private static void addIfRoom(List<Component> lines, int lineLimit, Component line) {
        if (lines.size() < lineLimit) {
            lines.add(line);
        }
    }

    private static String truncate(String value, int maxLength) {
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength - 1) + "…";
    }

    private static String hiddenPinHint(int count) {
        return "… " + count + " pinned quest" + (count == 1 ? "" : "s") + " hidden";
    }

    public record Header(
            Optional<String> campaignName,
            Optional<String> guidanceStep,
            Optional<String> wayfindingLine
    ) {
        public Header {
            Objects.requireNonNull(campaignName, "campaignName");
            Objects.requireNonNull(guidanceStep, "guidanceStep");
            Objects.requireNonNull(wayfindingLine, "wayfindingLine");
        }
    }

    public record SidebarQuest(String id, String name, List<SidebarObjective> objectives) {
        public SidebarQuest {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(objectives, "objectives");
            objectives = List.copyOf(objectives);
        }
    }

    public record SidebarObjective(String title, int current, int required) {
        public SidebarObjective {
            Objects.requireNonNull(title, "title");
        }
    }
}
