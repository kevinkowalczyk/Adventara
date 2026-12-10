package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignStateStore;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Map-backed campaign state for application tests; records which players were marked dirty. */
public final class InMemoryCampaignStateStore implements CampaignStateStore {

    private final Map<UUID, Map<CampaignId, CampaignStatus>> statuses = new HashMap<>();
    private final Map<UUID, CampaignId> trackedCampaigns = new HashMap<>();
    private final Set<UUID> dirtyPlayers = new HashSet<>();

    @Override
    public Optional<CampaignStatus> get(UUID playerId, CampaignId campaignId) {
        return Optional.ofNullable(statuses.getOrDefault(playerId, Map.of()).get(campaignId));
    }

    @Override
    public PlayerCampaignStatuses getAll(UUID playerId) {
        return new PlayerCampaignStatuses(playerId, statuses.getOrDefault(playerId, Map.of()));
    }

    @Override
    public void put(UUID playerId, CampaignId campaignId, CampaignStatus status) {
        statuses.computeIfAbsent(playerId, ignored -> new HashMap<>()).put(campaignId, status);
        dirtyPlayers.add(playerId);
    }

    @Override
    public void putAll(PlayerCampaignStatuses snapshot) {
        Map<CampaignId, CampaignStatus> current = statuses.computeIfAbsent(snapshot.player(), ignored -> new HashMap<>());
        snapshot.statuses().forEach(current::putIfAbsent);
    }

    @Override
    public Optional<CampaignId> getTrackedCampaignId(UUID playerId) {
        return Optional.ofNullable(trackedCampaigns.get(playerId));
    }

    @Override
    public void setTrackedCampaign(UUID playerId, CampaignId campaignId) {
        if (!campaignId.equals(trackedCampaigns.put(playerId, campaignId))) {
            dirtyPlayers.add(playerId);
        }
    }

    @Override
    public void clearTrackedCampaign(UUID playerId) {
        if (trackedCampaigns.remove(playerId) != null) {
            dirtyPlayers.add(playerId);
        }
    }

    public boolean isDirty(UUID playerId) {
        return dirtyPlayers.contains(playerId);
    }
}
