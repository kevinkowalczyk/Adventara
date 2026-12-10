package io.github.kevinkowalczyk.adventara.campaign.application.service;

import java.util.Collection;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignStateStore;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Answers campaign state questions from the gameplay store without changing it. */
@Service
@RequiredArgsConstructor
public class CampaignStateQueryService implements PlayerCampaignStateReader {

    private final CampaignStateStore store;

    @Override
    public Optional<CampaignId> getTrackedCampaignId(UUID playerId) {
        return store.getTrackedCampaignId(playerId);
    }

    @Override
    public Optional<CampaignStatus> getCampaignStatus(UUID playerId, CampaignId campaignId) {
        return store.get(playerId, campaignId);
    }

    @Override
    public Map<CampaignId, CampaignStatus> getCampaignStatuses(UUID playerId) {
        return Map.copyOf(store.getAll(playerId));
    }

    @Override
    public Collection<CampaignId> getCampaignIdsWithStatus(UUID playerId, CampaignStatus status) {
        return store.getAll(playerId).entrySet().stream()
                .filter(entry -> entry.getValue() == status)
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }
}
