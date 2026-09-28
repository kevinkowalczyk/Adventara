package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerQuestTracker {

    private final UUID player;
    private final QuestProgressCache progressCache;
    private final static int MAX_SCOREBOARD_LINES = 15;

    private final Map<String, Quest> activeQuests = new HashMap<>();

    private final Scoreboard scoreboard;
    private final Objective sidebarObjective;

    public PlayerQuestTracker(UUID player, QuestProgressCache progressCache) {
        this.player = player;
        this.progressCache = progressCache;

        this.scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();

        this.sidebarObjective = scoreboard.registerNewObjective(
                "quest_sidebar",
                Criteria.DUMMY,
                Component.text("✦ Quests ✦", NamedTextColor.GOLD, TextDecoration.BOLD)
        );
        this.sidebarObjective.setDisplaySlot(DisplaySlot.SIDEBAR);
    }

    public void track(Quest quest) {
        if (activeQuests.containsKey(quest.getId())) {
            return;
        }

        if (!hasSpaceFor(quest)) {
            Bukkit.getPlayer(player).sendMessage(Component.text(
                    "Scoreboard already full, Quest: " + quest.getId() + " cant be added. " +
                            "Unpin other Quests to free up space!",
                    NamedTextColor.RED)
            );
            return;
        }

        activeQuests.put(quest.getId(), quest);
        updateScoreboardDisplay();
    }

    public void update(Quest quest) {
        if (!activeQuests.containsKey(quest.getId())) {
            return;
        }

        activeQuests.put(quest.getId(), quest);
        updateScoreboardDisplay();
    }

    public boolean contains(String questKey) {
        return activeQuests.containsKey(questKey);
    }

    public void removeQuest(String questKey) {
        if (activeQuests.remove(questKey) != null) {

            // if there are no more Quests pinned make the Scoreboard invisible
            if (activeQuests.isEmpty()) {
                hideSidebar();
                return;
            }
            updateScoreboardDisplay();
        }
    }

    private void hideSidebar() {
        Player bukkitPlayer = Bukkit.getPlayer(this.player);

        if (bukkitPlayer == null) {
            return;
        }

        bukkitPlayer.setScoreboard(
                Bukkit.getScoreboardManager().getMainScoreboard()
        );
    }

    private void updateScoreboardDisplay() {
        this.sidebarObjective.displayName(
                Component.text("✦ Quests ✦", NamedTextColor.GOLD, TextDecoration.BOLD));

        Player bukkitPlayer = Bukkit.getPlayer(this.player);

        if (bukkitPlayer == null) {
            return;
        }

        for (String entry : scoreboard.getEntries()) {
            scoreboard.resetScores(entry);
        }

        int score = 15;
        int spacer = 0;

        for (Quest quest : activeQuests.values()) {
            score = addQuest(score, spacer++, quest);

            if (score <= 0) {
                break;
            }
        }

        if (bukkitPlayer.getScoreboard() != scoreboard) {
            bukkitPlayer.setScoreboard(scoreboard);
        }
    }

    private int addQuest(int score, int spacer, Quest quest) {
        sidebarObjective.getScore("§6▶ §e" + quest.getName()).setScore(score--);

        var optional = progressCache.get(this.player, quest.getId());

        if (optional.isPresent()) {
            QuestProgress progress = optional.get();

            for (var objective : quest.getObjectives()) {

                if (score <= 1) {
                    break;
                }

                int current = progress.getProgress(objective.getKey());
                int max = objective.getAmount();

                boolean finished = current >= max;

                String icon = finished ? "§a✔ " : "§7▸ ";
                String value = finished
                        ? "§a" + current + "/" + max
                        : "§e" + current + "§7/§f" + max;

                sidebarObjective.getScore(
                        icon + "§f" + objective.getTitle() + " §8(" + value + "§8)"
                ).setScore(score--);
            }
        }

        if (score > 1) {
            sidebarObjective.getScore("§" + Integer.toHexString(spacer)).setScore(score--);
        }
        return score;
    }

    private int checkLength(Quest quest) {
        int reserved = 2; // Quest-Name takes up one line, there's also one space added at the end
        return reserved + quest.getObjectives().size(); // Each Objective Takes up one line
    }

    private boolean hasSpaceFor(Quest quest) {
        return getUsedLines() + checkLength(quest) <= MAX_SCOREBOARD_LINES;
    }

    private int getUsedLines() {
        return activeQuests.values()
                .stream()
                .mapToInt(this::checkLength)
                .sum();
    }
}