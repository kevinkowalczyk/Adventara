package io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.cache;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignStateStore;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe in-memory campaign statuses and tracked campaign selections grouped by player, plus
 * the bulk operations used by load, save and unload. Player changes mark the owner dirty; loading
 * persisted data does not.
 */
@Component
@RequiredArgsConstructor
public final class CampaignLogCache implements CampaignStateStore {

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
    public void putAll(PlayerCampaignStatuses snapshot) {
        cache.compute(snapshot.player(), (ignored, campaigns) -> {
            if (campaigns == null) {
                campaigns = new PlayerCampaigns();
            }
            snapshot.statuses().forEach(campaigns.statuses::putIfAbsent);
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
    public PlayerCampaignStatuses getAll(UUID player) {
        return snapshotOf(player, cache.get(player));
    }

    /** Removes and returns a player's cached statuses. */
    public PlayerCampaignStatuses remove(UUID player) {
        return snapshotOf(player, cache.remove(player));
    }

    /** Returns immutable snapshots for every cached player. */
    public List<PlayerCampaignStatuses> getAllCached() {
        return List.copyOf(cache.entrySet().stream()
                .map(entry -> snapshotOf(entry.getKey(), entry.getValue()))
                .toList());
    }

    private static PlayerCampaignStatuses snapshotOf(UUID player, PlayerCampaigns campaigns) {
        return campaigns == null
                ? PlayerCampaignStatuses.empty(player)
                : new PlayerCampaignStatuses(player, campaigns.statuses);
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

    /** Restores a persisted tracked campaign without marking the player dirty. */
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

    /** Marks a player dirty without changing a campaign status. */
    public void markDirty(UUID player) {
        playerDataCache.markDirty(player);
    }

    /** Statuses and selection leave the cache together when a player unloads. */
    private static final class PlayerCampaigns {
        private final Map<CampaignId, CampaignStatus> statuses = new ConcurrentHashMap<>();
        private volatile CampaignId trackedCampaignId;
    }
}
