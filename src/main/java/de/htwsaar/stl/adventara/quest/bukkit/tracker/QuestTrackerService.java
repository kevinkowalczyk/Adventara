package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import de.htwsaar.stl.adventara.bukkit.coalescing.PlayerTaskCoalescer;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class QuestTrackerService {

    private final Map<UUID, PlayerQuestTracker> playerTrackers = new ConcurrentHashMap<>();
    private final QuestProgressCache progressCache;
    private final QuestStatusCache questStatusCache;
    private final QuestCatalogQuery questCatalog;
    private final PlayerTaskCoalescer coalescer;
    private final JavaPlugin plugin;

    public void removePlayer(UUID playerId) {
        playerTrackers.remove(playerId);
        coalescer.cancel(playerId, PlayerTaskCoalescer.Channel.QUEST_SCOREBOARD);
    }

    public void toggleTracking(UUID playerId, String questId) {
        schedulePlayerAction(playerId, player -> {
            PlayerQuestTracker tracker = playerTrackers.get(playerId);

            if (tracker != null && tracker.unpinQuest(questId)) {
                queueSidebarRefresh(player);
                return;
            }

            Optional<Quest> quest = questCatalog.getQuest(questId);
            if (quest.isEmpty() || !isActiveQuest(playerId, questId)) {
                return;
            }

            pinQuest(player, quest.get());
            queueSidebarRefresh(player);
        });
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
        return questStatusCache.get(playerId, questId)
                .filter(status -> status == QuestStatus.ACTIVE)
                .isPresent();
    }

    private void pinQuest(Player player, Quest quest) {
        PlayerQuestTracker tracker = playerTrackers.computeIfAbsent(
                player.getUniqueId(), ignored -> new PlayerQuestTracker(player, progressCache));

        if (!tracker.tryPinQuest(quest)) {
            player.sendMessage(Component.text(
                            "Your quest tracker is full. Unpin another quest before adding ",
                            NamedTextColor.RED)
                    .append(Component.text(
                            quest.getName(), NamedTextColor.YELLOW))
                    .append(Component.text(".", NamedTextColor.RED)));
        }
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
