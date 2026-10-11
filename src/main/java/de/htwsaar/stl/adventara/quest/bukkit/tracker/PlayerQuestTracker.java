package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.*;

/** Owns one player's pinned quests; accessed only on that player's entity scheduler. */
public final class PlayerQuestTracker {

    private final UUID playerId;
    private final QuestProgressCache progressCache;
    private final QuestSidebar sidebar;
    private final Map<String, Quest> pinnedQuests = new LinkedHashMap<>();

    public PlayerQuestTracker(Player player, QuestProgressCache progressCache) {
        this.playerId = player.getUniqueId();
        this.progressCache = progressCache;
        this.sidebar = new QuestSidebar(player);
    }

    public boolean isPinned(String questId) {
        return pinnedQuests.containsKey(questId);
    }

    public boolean tryPinQuest(Quest quest) {
        if (isPinned(quest.getId())) {
            return true;
        }

        if (!hasRoomFor(quest)) {
            return false;
        }

        pinnedQuests.put(quest.getId(), quest);
        return true;
    }

    public boolean unpinQuest(String questId) {
        return pinnedQuests.remove(questId) != null;
    }

    public void refreshSidebar(QuestCatalogQuery questCatalog) {
        refreshQuestDefinitions(questCatalog);

        if (pinnedQuests.isEmpty()) {
            sidebar.hide();
            return;
        }

        sidebar.show(buildSidebarLines());
    }

    private void refreshQuestDefinitions(QuestCatalogQuery questCatalog) {
        // Resolve definitions by stable ID, including definitions changed by reload.
        pinnedQuests.replaceAll((questId, previousDefinition) ->
                questCatalog.getQuest(questId).orElse(null));
        pinnedQuests.values().removeIf(Objects::isNull);
    }

    private List<Component> buildSidebarLines() {
        List<Component> lines = new ArrayList<>();

        for (Quest quest : pinnedQuests.values()) {
            if (!lines.isEmpty()) {
                lines.add(Component.empty());
            }

            lines.add(questHeading(quest));
            appendObjectiveLines(lines, quest);
        }

        // Reloaded definitions may have more objectives than when they were pinned.
        return List.copyOf(lines.subList(0, Math.min(lines.size(), QuestSidebar.MAX_LINES)));
    }

    private Component questHeading(Quest quest) {
        return Component.text("▶ ", NamedTextColor.GOLD)
                .append(Component.text(quest.getName(), NamedTextColor.YELLOW));
    }

    private void appendObjectiveLines(List<Component> lines, Quest quest) {
        var questProgress = progressCache.get(playerId, quest.getId());

        for (Objective objective : quest.getObjectives()) {
            int currentAmount = questProgress
                    .map(progress -> progress.getProgress(objective.getKey()))
                    .orElse(0);

            lines.add(objectiveLine(objective, currentAmount));
        }
    }

    private Component objectiveLine(Objective objective, int currentAmount) {
        int requiredAmount = objective.getAmount();
        boolean completed = currentAmount >= requiredAmount;

        return Component.text(completed ? "✔ " : "▸ ",
                        completed ? NamedTextColor.GREEN : NamedTextColor.GRAY)
                .append(Component.text(objective.getTitle(), NamedTextColor.WHITE))
                .append(Component.text(" (", NamedTextColor.DARK_GRAY))
                .append(Component.text(currentAmount,
                        completed ? NamedTextColor.GREEN : NamedTextColor.YELLOW))
                .append(Component.text("/", NamedTextColor.GRAY))
                .append(Component.text(requiredAmount,
                        completed ? NamedTextColor.GREEN : NamedTextColor.WHITE))
                .append(Component.text(")", NamedTextColor.DARK_GRAY));
    }

    private boolean hasRoomFor(Quest additionalQuest) {
        int questLineCount = pinnedQuests.values().stream()
                .mapToInt(this::requiredLinesForQuest)
                .sum();
        int separatorCount = pinnedQuests.size();

        return questLineCount + requiredLinesForQuest(additionalQuest) + separatorCount
                <= QuestSidebar.MAX_LINES;
    }

    private int requiredLinesForQuest(Quest quest) {
        return 1 + quest.getObjectives().size();
    }
}
