package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignOverviewEntry;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignOverviewQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.service.CampaignRequirementEvaluator;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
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
        Optional<CampaignId> trackedCampaignId = campaignState.getTrackedCampaignId(player);
        Map<CampaignId, CampaignStatus> campaignStatuses = campaignState.getCampaignStatuses(player).statuses();
        Map<QuestId, QuestStatus> questStatusSnapshot = questStatuses.allFor(player).statuses();
        Optional<String> nextGuidanceStep = trackedCampaignId
                .map(ignored -> guidanceQuery.getGuidance(player))
                .map(guidancePresenter::present)
                .flatMap(presentation -> presentation.highlightedStep())
                .map(text -> text.lines().findFirst().orElse(text));
        return campaigns.findAll().stream()
                .map(campaign -> card(campaign, trackedCampaignId,
                        campaignStatuses, questStatusSnapshot, nextGuidanceStep))
                .toList();
    }

    private CampaignOverviewEntry card(
            Campaign campaign,
            Optional<CampaignId> trackedCampaignId,
            Map<CampaignId, CampaignStatus> campaignStatuses,
            Map<QuestId, QuestStatus> questStatusSnapshot,
            Optional<String> nextGuidanceStep
    ) {
        CampaignId campaignId = campaign.getId();
        CampaignStatus status = campaignStatuses.getOrDefault(campaignId, CampaignStatus.LOCKED);
        List<QuestId> questIds = campaign.getQuests() == null
                ? List.of() : List.copyOf(campaign.getQuests());
        int completedCount = (int) questIds.stream()
                .filter(questId -> questStatusSnapshot.get(questId) == QuestStatus.COMPLETED)
                .count();
        boolean isTracked = status == CampaignStatus.IN_PROGRESS
                && trackedCampaignId.filter(campaignId::equals).isPresent();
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
            Map<CampaignId, CampaignStatus> campaignStatuses
    ) {
        return CampaignRequirementEvaluator.unmet(campaign, campaignStatuses).stream()
                .map(requirement -> campaignName(requirement.getCampaign()))
                .toList();
    }

    private String campaignName(CampaignId campaignId) {
        return campaigns.findById(campaignId)
                .map(CampaignOverviewQueryService::displayName)
                .orElse(campaignId.value());
    }

    private static String displayName(Campaign campaign) {
        return displayQuestName(campaign.getName(), campaign.getId().value());
    }

    private static String displayQuestName(String name, String fallback) {
        return name == null || name.isBlank() ? fallback : name;
    }
}
