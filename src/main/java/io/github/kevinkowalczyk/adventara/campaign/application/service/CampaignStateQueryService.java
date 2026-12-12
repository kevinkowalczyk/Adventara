package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignLogRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLog;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Answers campaign state questions from the live campaign logs without changing them. */
@Service
@RequiredArgsConstructor
public class CampaignStateQueryService implements PlayerCampaignStateReader {

    private final CampaignLogRepository logs;

    @Override
    public Optional<CampaignId> getTrackedCampaignId(UUID playerId) {
        return logs.find(playerId).flatMap(CampaignLog::trackedCampaign);
    }

    @Override
    public Optional<CampaignStatus> getCampaignStatus(UUID playerId, CampaignId campaignId) {
        return logs.find(playerId).flatMap(log -> log.statusOf(campaignId));
    }

    @Override
    public PlayerCampaignStatuses getCampaignStatuses(UUID playerId) {
        return logs.find(playerId)
                .map(CampaignLog::statuses)
                .orElseGet(() -> PlayerCampaignStatuses.empty(playerId));
    }

    @Override
    public Collection<CampaignId> getCampaignIdsWithStatus(UUID playerId, CampaignStatus status) {
        return logs.find(playerId)
                .map(log -> log.campaignsWithStatus(status))
                .orElseGet(Set::of);
    }
}
