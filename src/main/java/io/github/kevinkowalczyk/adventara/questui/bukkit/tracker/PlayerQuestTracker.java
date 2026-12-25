package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.QuestSidebar;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.QuestSidebarLayout;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.bukkit.entity.Player;

/** Owns one player's pinned quests; accessed only on that player's entity scheduler. */
public final class PlayerQuestTracker {

    private final UUID playerId;
    private final QuestProgressQuery progressQuery;
    private final QuestSidebar sidebar;
    private final QuestPins pins = new QuestPins(QuestSidebar.MAX_LINES);

    /** Whether the stored pins were restored; until then nothing is written back. */
    private boolean pinsRestored;

    /** Content of the last full refresh; empty when quests, pins or the story changed since. */
    private Optional<SidebarContent> content = Optional.empty();

    public PlayerQuestTracker(Player player, QuestProgressQuery progressQuery) {
        this.playerId = player.getUniqueId();
        this.progressQuery = progressQuery;
        this.sidebar = new QuestSidebar(player);
    }

    public boolean isPinned(QuestId questId) {
        return pins.isPinned(questId);
    }

    /** @return the ids of all pinned quests */
    public Set<QuestId> pinnedQuestIds() {
        return pins.questIds();
    }

    /** Unpins a pin or pins a known active or ready quest when it fits by itself. */
    public TrackingResult toggle(QuestId questId, Optional<Quest> definition, boolean trackable) {
        return pins.toggle(questId, definition, trackable);
    }

    public boolean unpinQuest(QuestId questId) {
        return pins.unpin(questId);
    }

    /** Restores the stored pins once, after the player's quest data has loaded. */
    void restorePins(List<QuestId> storedQuestIds, Function<QuestId, Optional<Quest>> definitions,
            Predicate<QuestId> trackable) {
        if (!pinsRestored) {
            pins.restore(storedQuestIds, definitions, trackable);
            pinsRestored = true;
        }
    }

    boolean pinsRestored() {
        return pinsRestored;
    }

    /** @return the pinned quest ids in pin order, as they are stored */
    List<QuestId> pinOrder() {
        return pins.orderedQuestIds();
    }

    /** Forces the next refresh to recompute the sidebar content. */
    void invalidateContent() {
        content = Optional.empty();
    }

    /** @return the cached content, or the computed one, which is then cached */
    SidebarContent content(Supplier<SidebarContent> compute) {
        if (content.isEmpty()) {
            content = Optional.of(compute.get());
        }
        return content.get();
    }

    public void refreshSidebar(QuestSidebarLayout.SidebarView view) {
        if (view.lines().isEmpty()) {
            sidebar.hide();
            return;
        }

        sidebar.show(view.title(), view.lines());
    }

    /**
     * @param completed whether a quest's objectives are all done (ready or completed); its
     *                  progress is no longer stored then
     */
    List<QuestSidebarLayout.SidebarQuest> pinnedSidebarQuests(
            QuestCatalogQuery questCatalog, Predicate<QuestId> completed) {
        // Resolve definitions by stable ID, including definitions changed by reload.
        pins.refreshDefinitions(questCatalog::getQuest);
        return pins.quests().stream()
                .map(quest -> sidebarQuest(quest, completed.test(quest.id())))
                .toList();
    }

    QuestSidebarLayout.SidebarQuest sidebarQuest(Quest quest, boolean completed) {
        return sidebarQuest(quest, progressQuery.progressOf(playerId, quest.id()), completed);
    }

    /** Ready quests have no stored progress anymore, so their objectives count as done. */
    static QuestSidebarLayout.SidebarQuest sidebarQuest(
            Quest quest, Map<ObjectiveKey, Integer> progress, boolean completed) {
        List<QuestSidebarLayout.SidebarObjective> objectives = quest.objectives().stream()
                .map(objective -> new QuestSidebarLayout.SidebarObjective(
                        objective.getTitle(),
                        completed ? objective.getAmount() : progress.getOrDefault(objective.getKey(), 0),
                        objective.getAmount()))
                .toList();
        return new QuestSidebarLayout.SidebarQuest(quest.id(), quest.name(), completed, objectives);
    }
}
