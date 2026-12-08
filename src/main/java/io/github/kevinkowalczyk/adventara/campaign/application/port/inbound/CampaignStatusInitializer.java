package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import java.util.UUID;

/** Creates initial statuses for campaigns a freshly loaded player does not know yet. */
public interface CampaignStatusInitializer {

    /**
     * Persists and caches {@code LOCKED} for every configured campaign without a cached status.
     * Existing statuses are never overwritten. Blocks on database I/O and must run on the
     * shared database worker after the persisted statuses were applied; persistence failures are
     * propagated to the caller. Publishes no events; availability is evaluated afterwards by the
     * campaign lifecycle.
     *
     * @param playerId loaded player
     */
    void initializeMissing(UUID playerId);
}
