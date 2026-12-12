package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLog;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLogSnapshot;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.cache.CampaignLogCache;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Puts campaign state into a real {@link CampaignLogCache} for integration tests. The {@code seed}
 * methods restore persisted state, so they do not mark the player dirty; {@link #changeStatus} is a
 * gameplay change, so it does.
 */
public final class CampaignLogs {

    private CampaignLogs() {
    }

    /** Sets statuses as if they were loaded, keeping the other cached statuses and the tracked campaign. */
    public static void seed(CampaignLogCache cache, UUID player, Map<CampaignId, CampaignStatus> statuses) {
        CampaignLogSnapshot current = snapshot(cache, player);
        Map<CampaignId, CampaignStatus> merged = new HashMap<>(current.statuses().statuses());
        merged.putAll(statuses);
        cache.put(CampaignLog.restore(new PlayerCampaignStatuses(player, merged), current.trackedCampaign()));
    }

    /** Sets one status as if it were loaded. See {@link #seed(CampaignLogCache, UUID, Map)}. */
    public static void seed(CampaignLogCache cache, UUID player, CampaignId campaignId, CampaignStatus status) {
        seed(cache, player, Map.of(campaignId, status));
    }

    /** Tracks a campaign as if the selection was loaded. The campaign must be in progress to be kept. */
    public static void seedTracked(CampaignLogCache cache, UUID player, CampaignId campaignId) {
        CampaignLogSnapshot current = snapshot(cache, player);
        cache.put(CampaignLog.restore(current.statuses(), Optional.of(campaignId)));
    }

    /** Sets one status as a gameplay change does, which marks the player dirty. */
    public static void changeStatus(CampaignLogCache cache, UUID player, CampaignId campaignId, CampaignStatus status) {
        seed(cache, player, campaignId, status);
        cache.changed(cache.find(player).orElseThrow());
    }

    private static CampaignLogSnapshot snapshot(CampaignLogCache cache, UUID player) {
        return cache.snapshotOf(player).orElseGet(() ->
                new CampaignLogSnapshot(PlayerCampaignStatuses.empty(player), Optional.empty()));
    }
}
