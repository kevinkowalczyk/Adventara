package de.htwsaar.stl.questplugin.campaign.infrastructure.cache;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class CampaignCacheImpl implements CampaignCache {

    private final Map<UUID, Map<String, CampaignStatus>> cache = new ConcurrentHashMap<>();
    private final PlayerDataCache playerDataCache;

    @Override
    public void put(UUID player, String campaignId, CampaignStatus status) {
        cache.computeIfAbsent(player, k -> new ConcurrentHashMap<>()).put(campaignId, status);
    }

    @Override
    public void putAll(UUID player, Map<String, CampaignStatus> campaignStatusMap) {
        cache.putIfAbsent(player, new ConcurrentHashMap<>(campaignStatusMap));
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
        return Map.copyOf(cache.get(player));
    }

    @Override
    public Map<String, CampaignStatus> remove(UUID player) {
        Map<String, CampaignStatus> campaignStatusMap = cache.remove(player);

        if (campaignStatusMap == null) {
            return Map.of();
        }

        return Map.copyOf(campaignStatusMap);
    }

    @Override
    public Map<UUID, Map<String, CampaignStatus>> getAllCached() {
        return Map.copyOf(cache);
    }

    @Override
    public void markDirty(UUID player) {
        playerDataCache.markDirty(player);
    }
}