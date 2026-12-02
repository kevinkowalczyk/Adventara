package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceState;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Player-indexed guidance snapshots for presentation tests. */
public final class InMemoryCampaignGuidanceQuery implements CampaignGuidanceQuery {

    private final Map<UUID, CampaignGuidance> snapshots = new HashMap<>();

    public void put(UUID player, CampaignGuidance guidance) {
        snapshots.put(player, guidance);
    }

    @Override
    public CampaignGuidance getGuidance(UUID player) {
        return snapshots.getOrDefault(player, new CampaignGuidance(0,
                CampaignGuidanceState.NO_TRACKED_CAMPAIGN, Optional.empty(), List.of()));
    }
}
