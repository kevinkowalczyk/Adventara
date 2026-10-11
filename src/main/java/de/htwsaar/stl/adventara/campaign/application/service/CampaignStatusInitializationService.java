package de.htwsaar.stl.adventara.campaign.application.service;

import de.htwsaar.stl.adventara.campaign.application.port.CampaignStateStore;
import de.htwsaar.stl.adventara.campaign.application.port.CampaignStatusRepository;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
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
        Set<String> known = store.getAll(playerId).keySet();
        List<String> missing = campaignRepository.findAll().stream()
                .map(Campaign::getId)
                .filter(campaignId -> !known.contains(campaignId))
                .toList();

        if (missing.isEmpty()) {
            return;
        }

        statusRepository.insertInitial(playerId, missing);
        store.putAll(playerId, missing.stream().collect(Collectors.toUnmodifiableMap(
                campaignId -> campaignId,
                ignored -> CampaignStatus.LOCKED
        )));
    }
}
