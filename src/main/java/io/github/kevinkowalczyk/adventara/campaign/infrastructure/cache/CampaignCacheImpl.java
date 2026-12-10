package io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.HashMap;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Thread-safe in-memory implementation of {@link CampaignCache}. */
@Component
@RequiredArgsConstructor
public class CampaignCacheImpl implements CampaignCache {

    private final Map<UUID, PlayerCampaigns> cache = new ConcurrentHashMap<>();
    private final PlayerDataCache playerDataCache;

    @Override
    public void put(UUID player, CampaignId campaignId, CampaignStatus status) {
        cache.compute(player, (ignored, campaigns) -> {
            if (campaigns == null) {
                campaigns = new PlayerCampaigns();
            }
            campaigns.statuses.put(campaignId, status);
            return campaigns;
        });
        markDirty(player);
    }

    @Override
    public void putAll(UUID player, Map<CampaignId, CampaignStatus> campaignStatusMap) {
        cache.compute(player, (ignored, campaigns) -> {
            if (campaigns == null) {
                campaigns = new PlayerCampaigns();
            }
            campaignStatusMap.forEach(campaigns.statuses::putIfAbsent);
            return campaigns;
        });
    }

    @Override
    public Optional<CampaignStatus> get(UUID player, CampaignId campaignId) {
        PlayerCampaigns campaigns = cache.get(player);

        if (campaigns == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(
                campaigns.statuses.get(campaignId)
        );
    }

    @Override
    public Map<CampaignId, CampaignStatus> getAll(UUID player) {
        PlayerCampaigns campaigns = cache.get(player);
        return campaigns == null ? Map.of() : Map.copyOf(campaigns.statuses);
    }

    @Override
    public Map<CampaignId, CampaignStatus> remove(UUID player) {
        PlayerCampaigns removed = cache.remove(player);
        if (removed == null) {
            return Map.of();
        }

        return Map.copyOf(removed.statuses);
    }

    @Override
    public Map<UUID, Map<CampaignId, CampaignStatus>> getAllCached() {
        Map<UUID, Map<CampaignId, CampaignStatus>> snapshot = new HashMap<>();
        cache.forEach((player, campaigns) -> snapshot.put(player, Map.copyOf(campaigns.statuses)));
        return Map.copyOf(snapshot);
    }

    @Override
    public void setTrackedCampaign(UUID playerId, CampaignId campaignId) {
        Objects.requireNonNull(campaignId, "campaignId");
        boolean[] changed = {false};
        cache.compute(playerId, (ignored, campaigns) -> {
            if (campaigns == null) {
                campaigns = new PlayerCampaigns();
            }
            changed[0] = !campaignId.equals(campaigns.trackedCampaignId);
            campaigns.trackedCampaignId = campaignId;
            return campaigns;
        });
        if (changed[0]) {
            markDirty(playerId);
        }
    }

    @Override
    public void loadTrackedCampaign(UUID playerId, Optional<CampaignId> campaignId) {
        cache.compute(playerId, (ignored, campaigns) -> {
            if (campaigns == null) {
                if (campaignId.isEmpty()) {
                    return null;
                }
                campaigns = new PlayerCampaigns();
            }
            campaigns.trackedCampaignId = campaignId.orElse(null);
            return campaigns;
        });
    }

    @Override
    public Optional<CampaignId> getTrackedCampaignId(UUID playerId) {
        PlayerCampaigns campaigns = cache.get(playerId);
        return campaigns == null ? Optional.empty() : Optional.ofNullable(campaigns.trackedCampaignId);
    }

    @Override
    public void clearTrackedCampaign(UUID playerId) {
        boolean[] changed = {false};
        cache.computeIfPresent(playerId, (ignored, campaigns) -> {
            changed[0] = campaigns.trackedCampaignId != null;
            campaigns.trackedCampaignId = null;
            return campaigns;
        });
        if (changed[0]) {
            markDirty(playerId);
        }
    }

    @Override
    public void markDirty(UUID player) {
        playerDataCache.markDirty(player);
    }

    /** Statuses and selection leave the cache together when a player unloads. */
    private static final class PlayerCampaigns {
        private final Map<CampaignId, CampaignStatus> statuses = new ConcurrentHashMap<>();
        private volatile CampaignId trackedCampaignId;
    }
}
