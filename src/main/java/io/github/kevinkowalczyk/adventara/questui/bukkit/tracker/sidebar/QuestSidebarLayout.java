package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Builds the sidebar: the tracked story as title, an optional short next step and route, then the
 * story's active quests and the manually pinned quests, separated by blank lines.
 *
 * <p>When everything does not fit, each quest shows the same maximum number of goals followed by
 * "+N more goals", so as many quests as possible stay visible. If not even one goal per quest
 * fits, the budget is filled in order and the remaining quests are summarized as
 * "+N more quests". Ready quests take a single "Ready to claim" line instead of their goals.</p>
 */
public final class QuestSidebarLayout {

    static final String NO_STORY_TITLE = "Tracked quests";
    static final String READY = "Ready to claim";
    static final int NAME_WIDTH = 26;
    static final int GOAL_WIDTH = 22;

    private QuestSidebarLayout() {
    }

    /**
     * @param header story title, next step and route; empty when story guidance is switched off
     * @param storyQuests active and ready quests of the tracked story, in story order
     * @param pinnedQuests manually pinned quests outside the story block
     * @param maxLines line budget of the scoreboard
     * @return title and lines; no lines means the sidebar is hidden
     */
    public static SidebarView build(
            Optional<Header> header,
            List<SidebarQuest> storyQuests,
            List<SidebarQuest> pinnedQuests,
            int maxLines
    ) {
        Objects.requireNonNull(header, "header");
        Objects.requireNonNull(storyQuests, "storyQuests");
        Objects.requireNonNull(pinnedQuests, "pinnedQuests");

        List<Component> lines = new ArrayList<>();
        header.flatMap(Header::nextStep).ifPresent(step -> addIfRoom(lines, maxLines,
                Component.text("★ ", NamedTextColor.GOLD)
                        .append(Component.text(step, NamedTextColor.WHITE))));
        header.flatMap(Header::wayfindingLine).ifPresent(route -> addIfRoom(lines, maxLines,
                Component.text("  " + route, NamedTextColor.GRAY)));

        List<SidebarQuest> quests = new ArrayList<>(storyQuests);
        quests.addAll(pinnedQuests);
        appendQuests(quests, lines, maxLines);

        Component title = Component.text("✦ " + header.flatMap(Header::campaignName).orElse(NO_STORY_TITLE),
                NamedTextColor.GOLD, TextDecoration.BOLD);
        return new SidebarView(title, lines);
    }

    private static void appendQuests(List<SidebarQuest> quests, List<Component> lines, int maxLines) {
        int longest = quests.stream().mapToInt(quest -> body(quest).size()).max().orElse(0);
        for (int cap = longest; cap >= 1; cap--) {
            List<Component> capped = capped(quests, cap, !lines.isEmpty());
            if (lines.size() + capped.size() <= maxLines) {
                lines.addAll(capped);
                return;
            }
        }
        appendInOrder(quests, lines, maxLines);
    }

    /** Renders every quest with at most {@code cap} goals each. */
    private static List<Component> capped(List<SidebarQuest> quests, int cap, boolean afterHeader) {
        List<Component> lines = new ArrayList<>();
        for (SidebarQuest quest : quests) {
            if (afterHeader || !lines.isEmpty()) {
                lines.add(Component.empty());
            }
            lines.add(heading(quest));
            List<Component> body = body(quest);
            lines.addAll(body.subList(0, Math.min(cap, body.size())));
            if (body.size() > cap) {
                lines.add(moreGoals(body.size() - cap));
            }
        }
        return lines;
    }

    /** Fallback for very small budgets: fills lines in order and summarizes the rest. */
    private static void appendInOrder(List<SidebarQuest> quests, List<Component> lines, int maxLines) {
        for (int index = 0; index < quests.size(); index++) {
            SidebarQuest quest = quests.get(index);
            boolean last = index == quests.size() - 1;
            // Keep one line for "+N more quests" unless this is the last quest.
            int limit = last ? maxLines : maxLines - 1;
            int separator = lines.isEmpty() ? 0 : 1;
            if (lines.size() + separator + 1 > limit) {
                if (lines.size() < maxLines) {
                    lines.add(moreQuests(quests.size() - index));
                }
                return;
            }
            addSeparator(lines, separator);
            lines.add(heading(quest));
            if (!body(quest).isEmpty() && lines.size() < limit) {
                lines.add(moreGoals(body(quest).size()));
            }
        }
    }

    private static void addSeparator(List<Component> lines, int separator) {
        if (separator == 1) {
            lines.add(Component.empty());
        }
    }

    private static Component moreGoals(int count) {
        return Component.text(" +" + count + " more goal" + (count == 1 ? "" : "s"), NamedTextColor.GRAY);
    }

    private static Component moreQuests(int count) {
        return Component.text("+" + count + " more quest" + (count == 1 ? "" : "s"), NamedTextColor.GRAY);
    }

    private static Component heading(SidebarQuest quest) {
        String name = fit(quest.name(), NAME_WIDTH);
        return quest.ready()
                ? Component.text("★ " + name, NamedTextColor.GOLD)
                : Component.text(name, NamedTextColor.AQUA);
    }

    private static List<Component> body(SidebarQuest quest) {
        if (quest.ready()) {
            return List.of(Component.text(" ✔ " + READY, NamedTextColor.GREEN));
        }
        return quest.objectives().stream().map(QuestSidebarLayout::goal).toList();
    }

    private static Component goal(SidebarObjective objective) {
        boolean done = objective.current() >= objective.required();
        int current = Math.min(objective.current(), objective.required());
        return Component.text(done ? " ✔ " : " ▸ ", done ? NamedTextColor.GREEN : NamedTextColor.GRAY)
                .append(Component.text(fit(objective.title(), GOAL_WIDTH),
                        done ? NamedTextColor.GRAY : NamedTextColor.WHITE))
                .append(Component.text(" " + current + "/" + objective.required(),
                        done ? NamedTextColor.GREEN : NamedTextColor.YELLOW));
    }

    private static void addIfRoom(List<Component> lines, int maxLines, Component line) {
        if (lines.size() < maxLines) {
            lines.add(line);
        }
    }

    static String fit(String value, int width) {
        return value.length() <= width ? value : value.substring(0, width - 1).stripTrailing() + "…";
    }

    /** What the sidebar shows; empty lines hide it. */
    public record SidebarView(Component title, List<Component> lines) {
        public SidebarView {
            Objects.requireNonNull(title, "title");
            lines = List.copyOf(lines);
        }
    }

    /**
     * @param campaignName tracked story, shown as the sidebar title
     * @param nextStep short next action, e.g. "Talk to Farmer Elin"; empty when the quests below
     *                 already say what to do
     * @param wayfindingLine active route, e.g. "⬈ 42 m"
     */
    public record Header(
            Optional<String> campaignName,
            Optional<String> nextStep,
            Optional<String> wayfindingLine
    ) {
        public Header {
            Objects.requireNonNull(campaignName, "campaignName");
            Objects.requireNonNull(nextStep, "nextStep");
            Objects.requireNonNull(wayfindingLine, "wayfindingLine");
        }
    }

    /** @param ready whether the quest waits for its rewards to be claimed */
    public record SidebarQuest(QuestId id, String name, boolean ready, List<SidebarObjective> objectives) {
        public SidebarQuest {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(name, "name");
            objectives = List.copyOf(objectives);
        }
    }

    public record SidebarObjective(String title, int current, int required) {
        public SidebarObjective {
            Objects.requireNonNull(title, "title");
        }
    }
}
