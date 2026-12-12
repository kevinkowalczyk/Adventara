package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignLogRepository;
import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignStatusRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Adds {@code LOCKED} statuses for campaigns introduced since the player's last session. */
@Service
@RequiredArgsConstructor
public class CampaignStatusInitializationService implements CampaignStatusInitializer {

    private final CampaignRepository campaignRepository;
    private final CampaignLogRepository logs;
    private final CampaignStatusRepository statusRepository;

    @Override
    public void initializeMissing(UUID playerId) {
        Set<CampaignId> known = logs.find(playerId)
                .map(log -> log.statuses().statuses().keySet())
                .orElseGet(Set::of);
        List<CampaignId> missing = campaignRepository.findAll().stream()
                .map(Campaign::getId)
                .filter(campaignId -> !known.contains(campaignId))
                .toList();

        if (missing.isEmpty()) {
            return;
        }

        statusRepository.insertInitial(playerId, missing);
        // The statuses are persisted above, so adding them to the log does not mark the player dirty.
        logs.of(playerId).addMissing(missing);
    }
}
