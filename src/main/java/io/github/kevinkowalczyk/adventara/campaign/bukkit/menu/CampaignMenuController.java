package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceSidebarControl;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.QuestGuidanceActions;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.QuestDetailOpener;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.bukkit.wayfinding.WayfinderService;
import io.github.kevinkowalczyk.adventara.bukkit.wayfinding.WayfindingTarget;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceState;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignOverviewEntry;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignPath;
import io.github.kevinkowalczyk.adventara.campaign.application.model.GuidanceLocation;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignInteractionUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignOverviewQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignPathQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUntrackingUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignCardModel;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignGuidanceStateCard;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignGuidanceStepCard;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignMenuTexts;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignPathNodeCard;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.detail.CampaignDetailMenu;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.overview.CampaignOverviewMenu;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.view.CampaignDetailView;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.view.CampaignOverviewView;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.view.CampaignPathView;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Owns campaign menu queries, navigation and action callbacks; renderers receive only views. */
@Component
@RequiredArgsConstructor
public class CampaignMenuController {

    private final MenuNavigator navigator;
    private final CampaignOverviewQuery overviewQuery;
    private final CampaignPathQuery pathQuery;
    private final CampaignGuidanceQuery guidanceQuery;
    private final PlayerCampaignStateReader campaignState;
    private final CampaignInteractionUseCase interactions;
    private final CampaignUntrackingUseCase untracking;
    private final ObjectProvider<QuestDetailOpener> questDetailOpeners;
    private final ObjectProvider<QuestGuidanceActions> questActions;
    private final WayfinderService wayfinder;
    private final MenuFeedback feedback;
    private final GuidanceSidebarControl sidebarControl;

    public void openOverview(Player player, AdventaraMenu parent) {
        new CampaignOverviewMenu(player, parent, navigator,
                overviewView(player.getUniqueId()), this).open(player);
    }

    public void openTracked(Player player, AdventaraMenu parent) {
        Optional<CampaignId> trackedCampaignId = campaignState.getTrackedCampaignId(player.getUniqueId());
        trackedCampaignId.ifPresentOrElse(
                campaignId -> openStory(player, campaignId, parent),
                () -> {
                    if (overviewQuery.overviewFor(player.getUniqueId()).isEmpty()) {
                        // Without campaigns there is no story to choose; the overview says so.
                        openOverview(player, parent);
                    } else {
                        openDetail(player, Optional.empty(), parent);
                    }
                });
    }

    public void openStory(Player player, CampaignId campaignId, AdventaraMenu parent) {
        openDetail(player, Optional.of(campaignId), parent);
    }

    public void openQuest(Player player, QuestId questId, AdventaraMenu parent) {
        Optional.ofNullable(questDetailOpeners.getIfAvailable()).ifPresentOrElse(
                opener -> opener.openDetail(player, questId.value(), parent),
                () -> feedback.error(player, MenuFeedback.UNAVAILABLE));
    }

    public void startOrTrack(Player player, CampaignCardModel card, CampaignOverviewMenu menu) {
        changeTracking(player, card.campaignId(), card.tracked());
        refreshOverview(menu);
    }

    public void trackOrUntrack(Player player, CampaignDetailMenu menu) {
        CampaignDetailView view = menu.view();
        view.campaignId().ifPresentOrElse(
                id -> changeTracking(player, id, view.tracked()),
                () -> feedback.error(player, MenuFeedback.UNAVAILABLE));
        refreshDetail(menu);
    }

    private void changeTracking(Player player, CampaignId campaignId, boolean untrack) {
        UUID playerId = player.getUniqueId();
        boolean currentlyTracked = campaignState.getTrackedCampaignId(playerId)
                .filter(campaignId::equals).isPresent();
        if (untrack) {
            if (!currentlyTracked) {
                feedback.error(player, MenuFeedback.UNAVAILABLE);
                return;
            }
            untracking.untrack(playerId, campaignId);
            feedback.info(player, CampaignMenuTexts.UNTRACKED);
            return;
        }
        Optional<CampaignStatus> status = campaignState.getCampaignStatus(playerId, campaignId);
        if (status.filter(value -> value == CampaignStatus.AVAILABLE
                || value == CampaignStatus.IN_PROGRESS).isEmpty()) {
            feedback.error(player, MenuFeedback.UNAVAILABLE);
            return;
        }
        interactions.interact(playerId, campaignId);
        if (campaignState.getTrackedCampaignId(playerId).filter(campaignId::equals).isPresent()) {
            feedback.success(player, status.orElseThrow() == CampaignStatus.AVAILABLE
                    ? CampaignMenuTexts.STARTED : CampaignMenuTexts.TRACKED);
        } else {
            feedback.error(player, MenuFeedback.UNAVAILABLE);
        }
    }

    public void performStep(Player player, CampaignGuidanceStepCard step, CampaignDetailMenu menu) {
        Runnable refresh = () -> {
            if (player.getOpenInventory().getTopInventory().getHolder() == menu) {
                refreshDetail(menu);
            }
        };
        switch (step.action()) {
            case CLAIM_REWARD, ACCEPT_FROM_JOURNAL -> Optional.ofNullable(questActions.getIfAvailable())
                    .ifPresentOrElse(
                            actions -> actions.interact(player, step.questId().value(), refresh),
                            () -> feedback.error(player, MenuFeedback.UNAVAILABLE));
            case TRACK_OBJECTIVES -> Optional.ofNullable(questActions.getIfAvailable())
                    .ifPresentOrElse(
                            actions -> actions.toggleTracking(player, step.questId().value(), refresh),
                            () -> feedback.error(player, MenuFeedback.UNAVAILABLE));
            case UNLOCK_AT_NPC, ACCEPT_AT_NPC, ACCEPT_IN_DIALOGUE -> step.location()
                    .ifPresentOrElse(
                            location -> wayfinder.startWayfinding(player, target(location),
                                    step.locationLabel().orElse(step.title())),
                            () -> feedback.info(player, CampaignMenuTexts.NO_CONTACT_LOCATION));
        }
    }

    public void waypointTo(Player player, CampaignGuidanceStepCard step) {
        step.location().ifPresentOrElse(
                location -> wayfinder.startWayfinding(player, target(location),
                        step.locationLabel().orElse(step.title())),
                () -> feedback.info(player, CampaignMenuTexts.NO_AREA_LOCATION));
    }

    private static WayfindingTarget target(GuidanceLocation location) {
        return new WayfindingTarget(location.world(), location.x(), location.z());
    }

    /** Answers a detail-menu action on the action bar. */
    public void info(Player player, String message) {
        feedback.info(player, message);
    }

    public SidebarPresence sidebarPresence(Player player, QuestId questId) {
        return Optional.ofNullable(questActions.getIfAvailable())
                .map(actions -> actions.sidebarPresence(player, questId.value()))
                .orElse(SidebarPresence.HIDDEN);
    }

    public void refreshOverview(CampaignOverviewMenu menu) {
        prepareOverview(menu);
        menu.render();
    }

    public void refreshDetail(CampaignDetailMenu menu) {
        prepareDetail(menu);
        menu.render();
    }

    public void prepareOverview(CampaignOverviewMenu menu) {
        menu.updateView(overviewView(menu.viewer().getUniqueId()));
    }

    public void prepareDetail(CampaignDetailMenu menu) {
        UUID playerId = menu.viewer().getUniqueId();
        Optional<CampaignId> campaignId = menu.view().campaignId()
                .or(() -> campaignState.getTrackedCampaignId(playerId));
        menu.updateView(detailView(playerId, campaignId));
    }

    public Lore summary(UUID playerId) {
        List<CampaignOverviewEntry> entries = overviewQuery.overviewFor(playerId);
        if (entries.isEmpty()) {
            return new LoreBuilder().text(CampaignMenuTexts.NO_CAMPAIGNS).build();
        }
        long inProgress = entries.stream()
                .filter(entry -> entry.status() == CampaignStatus.IN_PROGRESS)
                .count();
        long completed = entries.stream()
                .filter(entry -> entry.status() == CampaignStatus.COMPLETED)
                .count();
        Optional<CampaignOverviewEntry> tracked = entries.stream()
                .filter(CampaignOverviewEntry::tracked)
                .findFirst();
        LoreBuilder lore = new LoreBuilder();
        tracked.ifPresentOrElse(
                entry -> lore.text(CampaignMenuTexts.IN_PROGRESS_SUMMARY + entry.name(), MenuColor.ACTIVE),
                () -> lore.text(CampaignMenuTexts.NO_TRACKED_SUMMARY));
        return lore.text(CampaignMenuTexts.summary(completed, entries.size(), inProgress)).build();
    }

    private void openDetail(Player player, Optional<CampaignId> campaignId, AdventaraMenu parent) {
        new CampaignDetailMenu(player, parent, navigator,
                detailView(player.getUniqueId(), campaignId), this, sidebarControl).open(player);
    }

    private CampaignOverviewView overviewView(UUID playerId) {
        List<CampaignCardModel> cards = overviewQuery.overviewFor(playerId).stream()
                .map(CampaignCardModel::from)
                .toList();
        return new CampaignOverviewView(cards);
    }

    private CampaignDetailView detailView(UUID playerId, Optional<CampaignId> campaignId) {
        List<CampaignOverviewEntry> entries = overviewQuery.overviewFor(playerId);
        Optional<CampaignOverviewEntry> entry = campaignId.flatMap(id -> entries.stream()
                .filter(candidate -> candidate.campaignId().equals(id))
                .findFirst());
        Optional<CampaignPath> path = campaignId.flatMap(id -> pathQuery.pathOf(playerId, id));

        if (campaignId.isEmpty()) {
            CampaignGuidance guidance = guidanceQuery.getGuidance(playerId);
            return new CampaignDetailView(Optional.empty(), Optional.empty(), Optional.empty(),
                    false, List.of(), Optional.empty(),
                    guidance.steps().stream().map(CampaignGuidanceStepCard::from).toList(),
                    stateCard(guidance));
        }

        Optional<CampaignPathView> pathView = path.map(this::pathView);
        if (entry.isEmpty()) {
            return new CampaignDetailView(campaignId, Optional.empty(), Optional.empty(),
                    false, List.of(), pathView, List.of(),
                    Optional.of(new CampaignGuidanceStateCard(
                            "minecraft:barrier", CampaignMenuTexts.UNKNOWN_STORY, List.of())));
        }

        CampaignOverviewEntry campaign = entry.orElseThrow();
        if (!campaign.tracked()) {
            return new CampaignDetailView(campaignId, Optional.of(campaign.name()),
                    Optional.of(campaign.status()), false, campaign.unmetRequirements(), pathView, List.of(),
                    Optional.of(untrackedState(campaign)));
        }

        CampaignGuidance guidance = guidanceQuery.getGuidance(playerId);
        List<CampaignGuidanceStepCard> steps = guidance.steps().stream()
                .map(CampaignGuidanceStepCard::from)
                .toList();
        return new CampaignDetailView(campaignId, Optional.of(campaign.name()),
                Optional.of(campaign.status()), true, campaign.unmetRequirements(), pathView,
                steps, stateCard(guidance));
    }

    private CampaignPathView pathView(CampaignPath path) {
        int currentIndex = -1;
        for (int index = 0; index < path.nodes().size(); index++) {
            var status = path.nodes().get(index).status();
            if (status != QuestStatus.COMPLETED
                    && status != QuestStatus.LOCKED) {
                currentIndex = index;
                break;
            }
        }
        int highlightedIndex = currentIndex;
        List<CampaignPathNodeCard> nodes = IntStream.range(0, path.nodes().size())
                .mapToObj(index -> CampaignPathNodeCard.from(path.nodes().get(index), index == highlightedIndex))
                .toList();
        return new CampaignPathView(path.chapterLabel(), nodes);
    }

    private Optional<CampaignGuidanceStateCard> stateCard(CampaignGuidance guidance) {
        if (guidance.state() == CampaignGuidanceState.AVAILABLE) {
            return guidance.steps().isEmpty()
                    ? Optional.of(CampaignGuidanceStateCard.from(CampaignGuidanceState.NO_STEPS))
                    : Optional.empty();
        }
        return Optional.of(CampaignGuidanceStateCard.from(guidance.state()));
    }

    private CampaignGuidanceStateCard untrackedState(CampaignOverviewEntry campaign) {
        return switch (campaign.status()) {
            case LOCKED -> new CampaignGuidanceStateCard(
                    "minecraft:gray_stained_glass_pane", CampaignMenuTexts.LOCKED_STORY,
                    campaign.unmetRequirements());
            case AVAILABLE -> new CampaignGuidanceStateCard(
                    "minecraft:filled_map", CampaignMenuTexts.START_TO_SEE_STEPS, List.of());
            case COMPLETED -> new CampaignGuidanceStateCard(
                    "minecraft:emerald", CampaignMenuTexts.COMPLETED_STORY,
                    List.of(CampaignMenuTexts.COMPLETED_STORY_DETAILS));
            case IN_PROGRESS -> new CampaignGuidanceStateCard(
                    "minecraft:filled_map", CampaignMenuTexts.UNTRACKED_STORY, List.of());
        };
    }
}
