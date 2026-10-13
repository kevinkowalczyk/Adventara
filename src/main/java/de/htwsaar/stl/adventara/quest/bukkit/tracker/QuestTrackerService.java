package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import de.htwsaar.stl.adventara.bukkit.coalescing.PlayerTaskCoalescer;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class QuestTrackerService {

    private final Map<UUID, PlayerQuestTracker> playerTrackers = new ConcurrentHashMap<>();
    private final QuestProgressQuery progressQuery;
    private final QuestStatusQuery statusQuery;
    private final QuestCatalogQuery questCatalog;
    private final PlayerTaskCoalescer coalescer;
    private final JavaPlugin plugin;

    public void removePlayer(UUID playerId) {
        playerTrackers.remove(playerId);
        coalescer.cancel(playerId, PlayerTaskCoalescer.Channel.QUEST_SCOREBOARD);
    }

    /**
     * Unpins a tracked quest or pins an active one, then reports the outcome in the player's context.
     *
     * @param onResult called in the player's context unless the player left before execution
     */
    public void toggleTracking(UUID playerId, String questId, Consumer<TrackingResult> onResult) {
        schedulePlayerAction(playerId, player -> {
            PlayerQuestTracker tracker = playerTrackers.computeIfAbsent(
                    playerId, ignored -> new PlayerQuestTracker(player, progressQuery));
            TrackingResult result = tracker.toggle(
                    questId, questCatalog.getQuest(questId), isActiveQuest(playerId, questId));

            if (result == TrackingResult.PINNED || result == TrackingResult.UNPINNED) {
                queueSidebarRefresh(player);
            }
            onResult.accept(result);
        });
    }

    /**
     * Must be called in the player's context.
     *
     * @return the ids of the quests the player currently tracks
     */
    public Set<String> trackedQuests(UUID playerId) {
        PlayerQuestTracker tracker = playerTrackers.get(playerId);
        return tracker == null ? Set.of() : tracker.pinnedQuestIds();
    }

    public void untrackQuest(UUID playerId, String questId) {
        schedulePlayerAction(playerId, player -> {
            PlayerQuestTracker tracker = playerTrackers.get(playerId);

            if (tracker != null && tracker.unpinQuest(questId)) {
                queueSidebarRefresh(player);
            }
        });
    }

    public void requestSidebarRefresh(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        if (player != null) {
            queueSidebarRefresh(player);
        }
    }

    private boolean isActiveQuest(UUID playerId, String questId) {
        return statusQuery.isActive(playerId, questId);
    }

    private void queueSidebarRefresh(Player player) {
        UUID playerId = player.getUniqueId();
        PlayerQuestTracker tracker = playerTrackers.get(playerId);

        if (tracker == null) {
            return;
        }

        coalescer.scheduleNextTick(
                player,
                PlayerTaskCoalescer.Channel.QUEST_SCOREBOARD,
                () -> {
                    // Rebuild from current state rather than an individual progress event.
                    if (isCurrentPlayer(player) && playerTrackers.get(playerId) == tracker) {
                        tracker.refreshSidebar(questCatalog);
                    }
                });
    }

    private void schedulePlayerAction(UUID playerId, Consumer<Player> action) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) {
            return;
        }

        player.getScheduler().run(
                plugin,
                ignored -> {
                    if (isCurrentPlayer(player)) {
                        action.accept(player);
                    }
                }, null);
    }

    private boolean isCurrentPlayer(Player player) {
        return Bukkit.getPlayer(player.getUniqueId()) == player;
    }
}
