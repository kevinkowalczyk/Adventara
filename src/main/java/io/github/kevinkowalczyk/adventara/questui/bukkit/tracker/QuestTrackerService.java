package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.coalescing.PlayerTaskCoalescer;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceDisplayStatusQuery;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceSidebarControl;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignPath;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignPathNode;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignPathQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.QuestSidebar;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.QuestSidebarLayout;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.SidebarStepText;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class QuestTrackerService {

    private final Map<UUID, PlayerQuestTracker> playerTrackers = new ConcurrentHashMap<>();
    private final QuestProgressQuery progressQuery;
    private final QuestStatusQuery statusQuery;
    private final QuestCatalogQuery questCatalog;
    private final PlayerCampaignStateReader campaignState;
    private final CampaignPathQuery campaignPathQuery;
    private final CampaignGuidanceQuery campaignGuidanceQuery;
    private final GuidanceDisplayStatusQuery guidanceDisplayStatus;
    private final GuidanceSidebarControl sidebarControl;
    private final PlayerTaskCoalescer coalescer;
    private final QuestPinStorage pinStorage;
    private final JavaPlugin plugin;

    public void removePlayer(UUID playerId) {
        playerTrackers.remove(playerId);
        coalescer.cancel(playerId, PlayerTaskCoalescer.Channel.QUEST_SCOREBOARD);
    }

    /**
     * Unpins a tracked quest or pins an active or ready one, then reports the result in the player's
     * context.
     *
     * @param onResult called in the player's context unless the player left before execution
     */
    public void toggleTracking(UUID playerId, QuestId questId, Consumer<TrackingResult> onResult) {
        schedulePlayerAction(playerId, player -> {
            PlayerQuestTracker tracker = playerTrackers.computeIfAbsent(
                    playerId, ignored -> new PlayerQuestTracker(player, progressQuery));
            if (storyQuestIds(player).contains(questId)) {
                // The story block already shows it; a hidden extra pin would change nothing.
                onResult.accept(TrackingResult.SHOWN_BY_STORY);
                return;
            }
            TrackingResult result = tracker.toggle(
                    questId, questCatalog.getQuest(questId), isTrackableQuest(playerId, questId));

            if (result == TrackingResult.PINNED || result == TrackingResult.UNPINNED) {
                savePins(player, tracker);
                queueSidebarRefresh(player);
            }
            onResult.accept(result);
        });
    }

    /**
     * Must be called in the player's context.
     *
     * @return the player's pinned quests and the story quests the sidebar shows automatically
     */
    public TrackedQuests trackedQuests(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) {
            return TrackedQuests.NONE;
        }
        PlayerQuestTracker tracker = playerTrackers.get(playerId);
        return new TrackedQuests(tracker == null ? Set.of() : tracker.pinnedQuestIds(), storyQuestIds(player));
    }

    /** The tracked story's active and ready quests, if the player shows story guidance. */
    private Set<QuestId> storyQuestIds(Player player) {
        if (!sidebarControl.enabled(player)) {
            return Set.of();
        }
        return trackedCampaignPath(player.getUniqueId())
                .map(path -> path.nodes().stream()
                        .filter(node -> isTrackableStatus(node.status()))
                        .map(CampaignPathNode::questId)
                        .collect(Collectors.toUnmodifiableSet()))
                .orElse(Set.of());
    }

    public void untrackQuest(UUID playerId, QuestId questId) {
        schedulePlayerAction(playerId, player -> {
            PlayerQuestTracker tracker = playerTrackers.get(playerId);

            if (tracker != null && tracker.unpinQuest(questId)) {
                savePins(player, tracker);
                queueSidebarRefresh(player);
            }
        });
    }

    /**
     * Ensures a tracker exists after player data is ready and restores the stored pins that are
     * still active or ready.
     */
    public void playerLoaded(UUID playerId) {
        schedulePlayerAction(playerId, player -> {
            PlayerQuestTracker tracker = playerTrackers.computeIfAbsent(
                    playerId, ignored -> new PlayerQuestTracker(player, progressQuery));
            List<QuestId> stored = pinStorage.load(player);
            tracker.restorePins(stored, questCatalog::getQuest,
                    questId -> isTrackableQuest(playerId, questId));
            if (!tracker.pinOrder().equals(stored)) {
                savePins(player, tracker);
            }
            queueSidebarRefresh(player);
        });
    }

    /** Pins are only written after they were restored, so an early toggle cannot erase them. */
    private void savePins(Player player, PlayerQuestTracker tracker) {
        if (tracker.pinsRestored()) {
            pinStorage.save(player, tracker.pinOrder());
        }
    }

    /** Requests a coalesced sidebar refresh and initializes the tracker when needed. */
    public void requestSidebarRefresh(UUID playerId) {
        schedulePlayerAction(playerId, player -> {
            playerTrackers.computeIfAbsent(
                    playerId, ignored -> new PlayerQuestTracker(player, progressQuery));
            queueSidebarRefresh(player);
        });
    }

    /**
     * Requests a coalesced sidebar refresh after only the route line changed; the cached quests and
     * story guidance are reused, so walking with an active route stays cheap.
     */
    public void requestRouteRefresh(UUID playerId) {
        schedulePlayerAction(playerId, player -> {
            PlayerQuestTracker tracker = playerTrackers.get(playerId);
            if (tracker != null) {
                queueRender(player, tracker);
            }
        });
    }

    private boolean isTrackableQuest(UUID playerId, QuestId questId) {
        return statusQuery.statusOf(playerId, questId)
                .map(QuestTrackerService::isTrackableStatus)
                .orElse(false);
    }

    private boolean isReady(UUID playerId, QuestId questId) {
        return statusQuery.statusOf(playerId, questId).filter(QuestStatus.READY::equals).isPresent();
    }

    static boolean isTrackableStatus(QuestStatus status) {
        return status == QuestStatus.ACTIVE || status == QuestStatus.READY;
    }

    /** Queues a refresh that recomputes quests, pins and the story guidance. */
    private void queueSidebarRefresh(Player player) {
        PlayerQuestTracker tracker = playerTrackers.get(player.getUniqueId());
        if (tracker != null) {
            tracker.invalidateContent();
            queueRender(player, tracker);
        }
    }

    private void queueRender(Player player, PlayerQuestTracker tracker) {
        UUID playerId = player.getUniqueId();
        coalescer.scheduleNextTick(
                player,
                PlayerTaskCoalescer.Channel.QUEST_SCOREBOARD,
                () -> {
                    if (isCurrentPlayer(player) && playerTrackers.get(playerId) == tracker) {
                        renderSidebar(player, tracker);
                    }
                });
    }

    private void renderSidebar(Player player, PlayerQuestTracker tracker) {
        SidebarContent content = tracker.content(() -> sidebarContent(player, tracker));
        Optional<String> wayfindingLine = guidanceDisplayStatus.status(player.getUniqueId())
                .map(status -> status.sidebarLine());
        tracker.refreshSidebar(content.view(wayfindingLine));
    }

    private SidebarContent sidebarContent(Player player, PlayerQuestTracker tracker) {
        UUID playerId = player.getUniqueId();
        List<QuestSidebarLayout.SidebarQuest> pinnedQuests =
                tracker.pinnedSidebarQuests(questCatalog, questId -> isReady(playerId, questId));
        if (!sidebarControl.enabled(player)) {
            return new SidebarContent(false, Optional.empty(), Optional.empty(), List.of(), pinnedQuests);
        }
        Optional<CampaignPath> path = trackedCampaignPath(playerId);
        List<QuestSidebarLayout.SidebarQuest> storyQuests = path
                .map(value -> activeCampaignQuests(value, tracker))
                .orElse(List.of());
        Set<QuestId> storyQuestIds = storyQuests.stream()
                .map(QuestSidebarLayout.SidebarQuest::id)
                .collect(Collectors.toUnmodifiableSet());
        Optional<String> nextStep = campaignGuidanceQuery.getGuidance(playerId)
                .highlightedStep()
                .flatMap(SidebarStepText::of);
        return new SidebarContent(true, path.map(CampaignPath::name), nextStep, storyQuests,
                pinnedQuests.stream().filter(quest -> !storyQuestIds.contains(quest.id())).toList());
    }

    private Optional<CampaignPath> trackedCampaignPath(UUID playerId) {
        return campaignState.getTrackedCampaignId(playerId)
                .flatMap(campaignId -> campaignPathQuery.pathOf(playerId, campaignId));
    }

    private List<QuestSidebarLayout.SidebarQuest> activeCampaignQuests(
            CampaignPath path,
            PlayerQuestTracker tracker
    ) {
        return path.nodes().stream()
                .filter(node -> isTrackableStatus(node.status()))
                .map(node -> campaignQuest(node, tracker))
                .toList();
    }

    private QuestSidebarLayout.SidebarQuest campaignQuest(
            CampaignPathNode node,
            PlayerQuestTracker tracker
    ) {
        return questCatalog.getQuest(node.questId())
                .map(quest -> tracker.sidebarQuest(quest, node.status() == QuestStatus.READY))
                .orElseGet(() -> new QuestSidebarLayout.SidebarQuest(
                        node.questId(), node.questName(), node.status() == QuestStatus.READY, List.of()));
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
