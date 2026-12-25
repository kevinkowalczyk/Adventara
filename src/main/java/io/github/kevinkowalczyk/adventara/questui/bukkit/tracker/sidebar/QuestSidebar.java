package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

/** Applies component lines to a private scoreboard on the owning player's scheduler. */
public final class QuestSidebar {

    public static final int MAX_LINES = 15;

    private static final Component INITIAL_TITLE = Component.text("✦", NamedTextColor.GOLD);

    private final Player player;
    private final Scoreboard scoreboard;
    private final Objective sidebarObjective;

    private Scoreboard previousScoreboard;
    private List<Component> displayedLines = List.of();

    public QuestSidebar(Player player) {
        this.player = player;
        this.scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        this.sidebarObjective = scoreboard.registerNewObjective(
                "quest_sidebar", Criteria.DUMMY, INITIAL_TITLE);
        this.sidebarObjective.setDisplaySlot(DisplaySlot.SIDEBAR);
        this.sidebarObjective.numberFormat(NumberFormat.blank());
    }

    public void show(Component title, List<Component> lines) {
        if (!title.equals(sidebarObjective.displayName())) {
            sidebarObjective.displayName(title);
        }
        updateChangedLines(lines);
        removeUnusedLines(lines.size());
        displayedLines = List.copyOf(lines);

        if (player.getScoreboard() != scoreboard) {
            previousScoreboard = player.getScoreboard();
            player.setScoreboard(scoreboard);
        }
    }

    public void hide() {
        // Respect a scoreboard installed by another feature while ours was visible.
        if (player.getScoreboard() == scoreboard && previousScoreboard != null) {
            player.setScoreboard(previousScoreboard);
        }
        previousScoreboard = null;
    }

    private void updateChangedLines(List<Component> lines) {
        for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
            Component line = lines.get(lineIndex);

            if (lineIndex < displayedLines.size() && line.equals(displayedLines.get(lineIndex))) {
                continue;
            }

            Score score = sidebarObjective.getScore(entryIdForLine(lineIndex));
            score.customName(line);
            score.setScore(MAX_LINES - lineIndex);
        }
    }

    private void removeUnusedLines(int visibleLineCount) {
        for (int lineIndex = visibleLineCount; lineIndex < displayedLines.size(); lineIndex++) {
            scoreboard.resetScores(entryIdForLine(lineIndex));
        }
    }

    private String entryIdForLine(int lineIndex) {
        // Identity is separate from text, so identical objective titles and blank lines coexist.
        return "adventara_quest_line_" + lineIndex;
    }
}
