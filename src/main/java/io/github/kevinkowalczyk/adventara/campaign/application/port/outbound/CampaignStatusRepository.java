package io.github.kevinkowalczyk.adventara.campaign.application.port.outbound;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import java.util.Collection;
import java.util.UUID;

/** Persists campaign status rows outside the regular player save cycle. */
public interface CampaignStatusRepository {

    /**
     * Inserts {@code LOCKED} rows for campaigns the player has no persisted status for yet.
     * Blocks on database I/O; callers must not invoke it from a gameplay thread.
     *
     * @param playerId player owning the rows; created if not persisted yet
     * @param campaignIds identifiers of configured campaigns
     */
    void insertInitial(UUID playerId, Collection<CampaignId> campaignIds);
}
