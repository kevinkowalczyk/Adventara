package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressQuery;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.*;

/** Owns one player's pinned quests; accessed only on that player's entity scheduler. */
public final class PlayerQuestTracker {

    private final UUID playerId;
    private final QuestProgressQuery progressQuery;
    private final QuestSidebar sidebar;
    private final QuestPins pins = new QuestPins(QuestSidebar.MAX_LINES);

    public PlayerQuestTracker(Player player, QuestProgressQuery progressQuery) {
        this.playerId = player.getUniqueId();
        this.progressQuery = progressQuery;
        this.sidebar = new QuestSidebar(player);
    }

    public boolean isPinned(String questId) {
        return pins.isPinned(questId);
    }

    /** @return the ids of all pinned quests */
    public Set<String> pinnedQuestIds() {
        return pins.questIds();
    }

    /** Unpins a pinned quest, otherwise pins it if it is known, active and fits on the sidebar. */
    public TrackingResult toggle(String questId, Optional<Quest> definition, boolean active) {
        return pins.toggle(questId, definition, active);
    }

    public boolean unpinQuest(String questId) {
        return pins.unpin(questId);
    }

    public void refreshSidebar(QuestCatalogQuery questCatalog) {
        // Resolve definitions by stable ID, including definitions changed by reload.
        pins.refreshDefinitions(questCatalog::getQuest);

        if (pins.isEmpty()) {
            sidebar.hide();
            return;
        }

        sidebar.show(buildSidebarLines());
    }

    private List<Component> buildSidebarLines() {
        List<Component> lines = new ArrayList<>();

        for (Quest quest : pins.quests()) {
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
                .append(Component.text(quest.name(), NamedTextColor.YELLOW));
    }

    private void appendObjectiveLines(List<Component> lines, Quest quest) {
        Map<String, Integer> questProgress = progressQuery.progressOf(playerId, quest.id());

        for (Objective objective : quest.objectives()) {
            int currentAmount = questProgress.getOrDefault(objective.getKey(), 0);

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
}
