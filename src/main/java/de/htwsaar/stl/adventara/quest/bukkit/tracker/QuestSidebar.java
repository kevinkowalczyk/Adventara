package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

import java.util.List;

/** Applies component lines to a private scoreboard on the owning player's scheduler. */
final class QuestSidebar {

    static final int MAX_LINES = 15;

    private static final Component TITLE =
            Component.text("✦ Quests ✦", NamedTextColor.GOLD, TextDecoration.BOLD);

    private final Player player;
    private final Scoreboard scoreboard;
    private final Objective sidebarObjective;

    private Scoreboard previousScoreboard;
    private List<Component> displayedLines = List.of();

    QuestSidebar(Player player) {
        this.player = player;
        this.scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        this.sidebarObjective = scoreboard.registerNewObjective(
                "quest_sidebar", Criteria.DUMMY, TITLE);
        this.sidebarObjective.setDisplaySlot(DisplaySlot.SIDEBAR);
        this.sidebarObjective.numberFormat(NumberFormat.blank());
    }

    void show(List<Component> lines) {
        updateChangedLines(lines);
        removeUnusedLines(lines.size());
        displayedLines = List.copyOf(lines);

        if (player.getScoreboard() != scoreboard) {
            previousScoreboard = player.getScoreboard();
            player.setScoreboard(scoreboard);
        }
    }

    void hide() {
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
