package de.htwsaar.stl.adventara.campaign.application.service;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidance;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignOverviewEntry;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignOverviewQuery;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.domain.service.CampaignRequirementEvaluator;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Creates the player's campaign cards from configured definitions and cache-backed status. */
@Service
public class CampaignOverviewQueryService implements CampaignOverviewQuery {

    private final PlayerCampaignStateReader campaignState;
    private final CampaignRepository campaigns;
    private final CampaignGuidanceQuery guidanceQuery;
    private final QuestStatusQuery questStatuses;
    private final CampaignGuidancePresenter guidancePresenter = new CampaignGuidancePresenter();

    public CampaignOverviewQueryService(
            PlayerCampaignStateReader campaignState,
            CampaignRepository campaigns,
            CampaignGuidanceQuery guidanceQuery,
            QuestStatusQuery questStatuses
    ) {
        this.campaignState = Objects.requireNonNull(campaignState, "campaignState");
        this.campaigns = Objects.requireNonNull(campaigns, "campaigns");
        this.guidanceQuery = Objects.requireNonNull(guidanceQuery, "guidanceQuery");
        this.questStatuses = Objects.requireNonNull(questStatuses, "questStatuses");
    }

    @Override
    public List<CampaignOverviewEntry> overviewFor(UUID player) {
        Objects.requireNonNull(player, "player");
        Optional<String> trackedCampaign = campaignState.getTrackedCampaign(player);
        Map<String, CampaignStatus> campaignStatuses = campaignState.getCampaignStatuses(player);
        Map<String, QuestStatus> questStatusSnapshot = questStatuses.allFor(player);
        Optional<String> nextGuidanceStep = trackedCampaign
                .map(ignored -> guidanceQuery.getGuidance(player))
                .map(guidancePresenter::present)
                .flatMap(presentation -> presentation.highlightedStep())
                .map(text -> text.lines().findFirst().orElse(text));
        return campaigns.findAll().stream()
                .map(campaign -> card(campaign, trackedCampaign,
                        campaignStatuses, questStatusSnapshot, nextGuidanceStep))
                .toList();
    }

    private CampaignOverviewEntry card(
            Campaign campaign,
            Optional<String> trackedCampaign,
            Map<String, CampaignStatus> campaignStatuses,
            Map<String, QuestStatus> questStatusSnapshot,
            Optional<String> nextGuidanceStep
    ) {
        String campaignId = campaign.getId();
        CampaignStatus status = campaignStatuses.getOrDefault(campaignId, CampaignStatus.LOCKED);
        List<String> questIds = campaign.getQuests() == null
                ? List.of() : List.copyOf(campaign.getQuests());
        int completedCount = (int) questIds.stream()
                .filter(questId -> questStatusSnapshot.get(questId) == QuestStatus.COMPLETED)
                .count();
        boolean isTracked = status == CampaignStatus.IN_PROGRESS
                && trackedCampaign.filter(campaignId::equals).isPresent();
        Optional<String> nextStep = isTracked
                ? nextGuidanceStep
                : Optional.empty();
        List<String> unmetRequirements = status == CampaignStatus.LOCKED
                ? unmetRequirementNames(campaign, campaignStatuses)
                : List.of();
        return new CampaignOverviewEntry(
                campaignId,
                displayName(campaign),
                status,
                isTracked,
                campaign.getDescription() == null ? "" : campaign.getDescription(),
                completedCount,
                questIds.size(),
                nextStep,
                unmetRequirements);
    }

    private List<String> unmetRequirementNames(
            Campaign campaign,
            Map<String, CampaignStatus> campaignStatuses
    ) {
        return CampaignRequirementEvaluator.unmet(campaign, campaignStatuses).stream()
                .map(requirement -> campaignName(requirement.getCampaign()))
                .toList();
    }

    private String campaignName(String campaignId) {
        return campaigns.findById(campaignId)
                .map(CampaignOverviewQueryService::displayName)
                .orElse(campaignId);
    }

    private static String displayName(Campaign campaign) {
        return displayQuestName(campaign.getName(), campaign.getId());
    }

    private static String displayQuestName(String name, String fallback) {
        return name == null || name.isBlank() ? fallback : name;
    }
}
