package io.github.kevinkowalczyk.adventara.campaign.domain.model;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Immutable snapshot of one player's campaign statuses. */
public record PlayerCampaignStatuses(UUID player, Map<CampaignId, CampaignStatus> statuses) {

    public PlayerCampaignStatuses {
        Objects.requireNonNull(player, "player");
        statuses = Map.copyOf(statuses);
    }

    public static PlayerCampaignStatuses empty(UUID player) {
        return new PlayerCampaignStatuses(player, Map.of());
    }

    public Optional<CampaignStatus> statusOf(CampaignId campaignId) {
        return Optional.ofNullable(statuses.get(campaignId));
    }

    public boolean isEmpty() {
        return statuses.isEmpty();
    }
}
