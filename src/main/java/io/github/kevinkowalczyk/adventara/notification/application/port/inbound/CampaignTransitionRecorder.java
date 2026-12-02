package io.github.kevinkowalczyk.adventara.notification.application.port.inbound;

import io.github.kevinkowalczyk.adventara.notification.application.model.CampaignTransition;
import java.util.UUID;

/** Accepts lifecycle notice facts and ends their login-scoped coordination on logout. */
public interface CampaignTransitionRecorder {

    /**
     * Records one existing campaign or quest transition notice for deferred player-context work.
     * May be called from any context; the implementation owns delayed player scheduling.
     * Players without ready data receive no notice. Successful return records a fact,
     * not successful delivery; failed batches are logged without automatically replaying notices.
     *
     * @param playerId the recipient whose current login generation receives the notice
     * @param transition the immutable event category and subject identifier
     */
    void record(UUID playerId, CampaignTransition transition);

    /**
     * Discards pending transition notices and guidance deduplication after the player leaves.
     * Invoke for the immediate logout signal, not for a replay of an earlier login.
     * This operation is idempotent and may be called from any execution context.
     *
     * @param playerId the player whose active login session ended
     */
    void logout(UUID playerId);

}
