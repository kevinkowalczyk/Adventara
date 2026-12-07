package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.campaign.application.port.CampaignStateStore;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Map-backed campaign state for application tests; records which players were marked dirty. */
public final class InMemoryCampaignStateStore implements CampaignStateStore {

    private final Map<UUID, Map<String, CampaignStatus>> statuses = new HashMap<>();
    private final Map<UUID, String> trackedCampaigns = new HashMap<>();
    private final Set<UUID> dirtyPlayers = new HashSet<>();

    @Override
    public Optional<CampaignStatus> get(UUID playerId, String campaignId) {
        return Optional.ofNullable(statuses.getOrDefault(playerId, Map.of()).get(campaignId));
    }

    @Override
    public Map<String, CampaignStatus> getAll(UUID playerId) {
        return Map.copyOf(statuses.getOrDefault(playerId, Map.of()));
    }

    @Override
    public void put(UUID playerId, String campaignId, CampaignStatus status) {
        statuses.computeIfAbsent(playerId, ignored -> new HashMap<>()).put(campaignId, status);
        dirtyPlayers.add(playerId);
    }

    @Override
    public void putAll(UUID playerId, Map<String, CampaignStatus> newStatuses) {
        Map<String, CampaignStatus> current = statuses.computeIfAbsent(playerId, ignored -> new HashMap<>());
        newStatuses.forEach(current::putIfAbsent);
    }

    @Override
    public Optional<String> getTrackedCampaignId(UUID playerId) {
        return Optional.ofNullable(trackedCampaigns.get(playerId));
    }

    @Override
    public void setTrackedCampaign(UUID playerId, String campaignId) {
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
