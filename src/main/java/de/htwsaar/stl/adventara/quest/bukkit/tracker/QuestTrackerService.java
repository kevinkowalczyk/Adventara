package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import de.htwsaar.stl.adventara.bukkit.coalescing.PlayerTaskCoalescer;
import de.htwsaar.stl.adventara.bukkit.gui.guidance.GuidanceDisplayStatusQuery;
import de.htwsaar.stl.adventara.bukkit.gui.guidance.GuidanceSidebarControl;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignPath;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignPathNode;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignPathQuery;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.sidebar.QuestSidebar;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.sidebar.QuestSidebarLayout;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.sidebar.SidebarStepText;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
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
    public void toggleTracking(UUID playerId, String questId, Consumer<TrackingResult> onResult) {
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
    private Set<String> storyQuestIds(Player player) {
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

    public void untrackQuest(UUID playerId, String questId) {
        schedulePlayerAction(playerId, player -> {
            PlayerQuestTracker tracker = playerTrackers.get(playerId);

            if (tracker != null && tracker.unpinQuest(questId)) {
                queueSidebarRefresh(player);
            }
        });
    }

    /**
     * Ensures an initial tracker exists after player data is ready, even before any quest is pinned.
     */
    public void playerLoaded(UUID playerId) {
        requestSidebarRefresh(playerId);
    }

    /** Requests a coalesced sidebar refresh and initializes the tracker when needed. */
    public void requestSidebarRefresh(UUID playerId) {
        schedulePlayerAction(playerId, player -> {
            playerTrackers.computeIfAbsent(
                    playerId, ignored -> new PlayerQuestTracker(player, progressQuery));
            queueSidebarRefresh(player);
        });
    }

    private boolean isTrackableQuest(UUID playerId, String questId) {
        return statusQuery.statusOf(playerId, questId)
                .map(QuestTrackerService::isTrackableStatus)
                .orElse(false);
    }

    private boolean isReady(UUID playerId, String questId) {
        return statusQuery.statusOf(playerId, questId).filter(QuestStatus.READY::equals).isPresent();
    }

    static boolean isTrackableStatus(QuestStatus status) {
        return status == QuestStatus.ACTIVE || status == QuestStatus.READY;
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
                    if (isCurrentPlayer(player) && playerTrackers.get(playerId) == tracker) {
                        renderSidebar(player, tracker);
                    }
                });
    }

    private void renderSidebar(Player player, PlayerQuestTracker tracker) {
        List<QuestSidebarLayout.SidebarQuest> pinnedQuests =
                tracker.pinnedSidebarQuests(questCatalog, questId -> isReady(player.getUniqueId(), questId));
        boolean guidanceEnabled = sidebarControl.enabled(player);
        Optional<CampaignPath> path = guidanceEnabled ? trackedCampaignPath(player.getUniqueId())
                : Optional.empty();
        List<QuestSidebarLayout.SidebarQuest> automaticQuests = path
                .map(value -> activeCampaignQuests(value, tracker))
                .orElse(List.of());
        Set<String> automaticQuestIds = automaticQuests.stream()
                .map(QuestSidebarLayout.SidebarQuest::id)
                .collect(Collectors.toUnmodifiableSet());
        List<QuestSidebarLayout.SidebarQuest> visiblePins = guidanceEnabled
                ? pinnedQuests.stream().filter(quest -> !automaticQuestIds.contains(quest.id())).toList()
                : pinnedQuests;

        QuestSidebarLayout.SidebarView view = QuestSidebarLayout.build(
                guidanceEnabled ? guidanceHeader(player.getUniqueId(), path) : Optional.empty(),
                automaticQuests,
                visiblePins,
                QuestSidebar.MAX_LINES);
        tracker.refreshSidebar(view);
    }

    private Optional<CampaignPath> trackedCampaignPath(UUID playerId) {
        return campaignState.getTrackedCampaign(playerId)
                .flatMap(campaignId -> campaignPathQuery.pathOf(playerId, campaignId));
    }

    private Optional<QuestSidebarLayout.Header> guidanceHeader(
            UUID playerId,
            Optional<CampaignPath> path
    ) {
        Optional<String> campaignName = path.map(CampaignPath::name);
        Optional<String> nextStep = campaignGuidanceQuery.getGuidance(playerId)
                .highlightedStep()
                .flatMap(SidebarStepText::of);
        Optional<String> wayfindingLine = guidanceDisplayStatus.status(playerId)
                .map(status -> status.sidebarLine());

        if (campaignName.isEmpty() && nextStep.isEmpty() && wayfindingLine.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new QuestSidebarLayout.Header(
                campaignName, nextStep, wayfindingLine));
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
