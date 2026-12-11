package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignStateStore;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignStatusRepository;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Adds {@code LOCKED} statuses for campaigns introduced since the player's last session. */
@Service
@RequiredArgsConstructor
public class CampaignStatusInitializationService implements CampaignStatusInitializer {

    private final CampaignRepository campaignRepository;
    private final CampaignStateStore store;
    private final CampaignStatusRepository statusRepository;

    @Override
    public void initializeMissing(UUID playerId) {
        Set<CampaignId> known = store.getAll(playerId).statuses().keySet();
        List<CampaignId> missing = campaignRepository.findAll().stream()
                .map(Campaign::getId)
                .filter(campaignId -> !known.contains(campaignId))
                .toList();

        if (missing.isEmpty()) {
            return;
        }

        statusRepository.insertInitial(playerId, missing);
        store.putAll(new PlayerCampaignStatuses(playerId, missing.stream().collect(Collectors.toUnmodifiableMap(
                campaignId -> campaignId,
                ignored -> CampaignStatus.LOCKED
        ))));
    }
}
