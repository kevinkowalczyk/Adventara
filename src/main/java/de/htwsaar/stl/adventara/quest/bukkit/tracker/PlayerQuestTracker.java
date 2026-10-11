package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressQuery;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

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

    /** Unpins a pin or pins a known active or ready quest when it fits by itself. */
    public TrackingResult toggle(String questId, Optional<Quest> definition, boolean trackable) {
        return pins.toggle(questId, definition, trackable);
    }

    public boolean unpinQuest(String questId) {
        return pins.unpin(questId);
    }

    public void refreshSidebar(List<Component> lines) {
        if (lines.isEmpty()) {
            sidebar.hide();
            return;
        }

        sidebar.show(lines);
    }

    List<QuestSidebarLayout.SidebarQuest> pinnedSidebarQuests(QuestCatalogQuery questCatalog) {
        // Resolve definitions by stable ID, including definitions changed by reload.
        pins.refreshDefinitions(questCatalog::getQuest);
        return pins.quests().stream().map(this::sidebarQuest).toList();
    }

    QuestSidebarLayout.SidebarQuest sidebarQuest(Quest quest) {
        Map<String, Integer> questProgress = progressQuery.progressOf(playerId, quest.id());
        List<QuestSidebarLayout.SidebarObjective> objectives = quest.objectives().stream()
                .map(objective -> sidebarObjective(objective, questProgress))
                .toList();
        return new QuestSidebarLayout.SidebarQuest(quest.id(), quest.name(), objectives);
    }

    private static QuestSidebarLayout.SidebarObjective sidebarObjective(
            Objective objective,
            Map<String, Integer> questProgress
    ) {
        return new QuestSidebarLayout.SidebarObjective(
                objective.getTitle(),
                questProgress.getOrDefault(objective.getKey(), 0),
                objective.getAmount());
    }
}
