package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import java.util.UUID;

/** Reads next-step guidance for the campaign a player currently tracks. */
public interface CampaignGuidanceQuery {

    /**
     * Builds immutable guidance from the player's current loaded campaign, quest and progress
     * caches.
     *
     * <p>This synchronous, read-only query may run on any thread. Its cache snapshots do not form a
     * transaction across features, so actions must recheck current conditions when performed. The
     * query does not access Bukkit, schedule work, load definitions, or mutate player state.</p>
     *
     * <p>The result distinguishes loading, load failure, unavailable sessions, absent tracking and
     * no currently derivable steps. Rewards precede active objectives and new offers; campaign
     * definition order breaks ties. A detected login change discards all earlier steps. The
     * returned guidance describes possible actions and does not reserve an offer.</p>
     *
     * @param playerId the player whose tracked campaign is read
     * @return the readiness state and, when the snapshot is ready, its ordered guidance steps
     * @throws NullPointerException if {@code playerId} is {@code null}
     */
    CampaignGuidance getGuidance(UUID playerId);
}
