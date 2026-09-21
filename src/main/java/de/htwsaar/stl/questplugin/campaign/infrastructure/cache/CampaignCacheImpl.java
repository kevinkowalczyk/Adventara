package de.htwsaar.stl.questplugin.campaign.infrastructure.cache;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Thread-safe in-memory implementation of {@link CampaignCache}. */
@Component
@RequiredArgsConstructor
public class CampaignCacheImpl implements CampaignCache {

    private final Map<UUID, Map<String, CampaignStatus>> cache = new ConcurrentHashMap<>();
    private final Map<UUID, String> trackedCampaigns = new ConcurrentHashMap<>();
    private final PlayerDataCache playerDataCache;

    @Override
    public void put(UUID player, String campaignId, CampaignStatus status) {
        cache.computeIfAbsent(player, k -> new ConcurrentHashMap<>()).put(campaignId, status);
        markDirty(player);
    }

    @Override
    public void putAll(UUID player, Map<String, CampaignStatus> campaignStatusMap) {
        Map<String, CampaignStatus> playerCampaigns =
                cache.computeIfAbsent(player, ignored -> new ConcurrentHashMap<>());
        campaignStatusMap.forEach(playerCampaigns::putIfAbsent);
    }

    @Override
    public Optional<CampaignStatus> get(UUID player, String campaignId) {
        Map<String, CampaignStatus> campaignStatusMap = cache.get(player);

        if (campaignStatusMap == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(
                campaignStatusMap.get(campaignId)
        );
    }

    @Override
    public Map<String, CampaignStatus> getAll(UUID player) {
        Map<String, CampaignStatus> statuses = cache.get(player);
        return statuses == null ? Map.of() : Map.copyOf(statuses);
    }

    @Override
    public Map<String, CampaignStatus> remove(UUID player) {
        Map<String, CampaignStatus> campaignStatusMap = cache.remove(player);
        trackedCampaigns.remove(player);

        if (campaignStatusMap == null) {
            return Map.of();
        }

        return Map.copyOf(campaignStatusMap);
    }

    @Override
    public Map<UUID, Map<String, CampaignStatus>> getAllCached() {
        Map<UUID, Map<String, CampaignStatus>> snapshot = new ConcurrentHashMap<>();
        cache.forEach((player, statuses) -> snapshot.put(player, Map.copyOf(statuses)));
        return Map.copyOf(snapshot);
    }

    @Override
    public void setTrackedCampaign(UUID playerId, String campaignId) {
        String previousCampaignId = trackedCampaigns.put(playerId, campaignId);
        if (!campaignId.equals(previousCampaignId)) {
            markDirty(playerId);
        }
    }

    @Override
    public void loadTrackedCampaign(UUID playerId, Optional<String> campaignId) {
        campaignId.ifPresentOrElse(
                value -> trackedCampaigns.put(playerId, value),
                () -> trackedCampaigns.remove(playerId)
        );
    }

    @Override
    public Optional<String> getTrackedCampaign(UUID playerId) {
        return Optional.ofNullable(trackedCampaigns.get(playerId));
    }

    @Override
    public void clearTrackedCampaign(UUID playerId) {
        if (trackedCampaigns.remove(playerId) != null) {
            markDirty(playerId);
        }
    }

    @Override
    public void markDirty(UUID player) {
        playerDataCache.markDirty(player);
    }
}
