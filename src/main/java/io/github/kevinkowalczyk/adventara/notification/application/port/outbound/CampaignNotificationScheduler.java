package io.github.kevinkowalczyk.adventara.notification.application.port.outbound;

import io.github.kevinkowalczyk.adventara.TaskHandle;
import java.time.Duration;
import java.util.UUID;

/** Defers lifecycle feedback until its recipient's current interaction has finished. */
public interface CampaignNotificationScheduler {

    /**
     * Delays work and dispatches it to the connected recipient's owning execution context.
     * Implementations must queue the callback rather than execute it inline during submission.
     * The callback follows the recipient if ownership changes. No platform state is exposed.
     * Callers must still validate login generation because cancellation cannot withdraw a
     * player callback that has already been dispatched.
     *
     * @param playerId connected recipient whose context will execute the callback
     * @param delay non-negative batching window before dispatch
     * @param ready callback invoked in the recipient's context after the delay
     * @param unavailable callback invoked if ownership dispatch is rejected or fails;
     *                    its execution context is unspecified
     * @return cancellable handle for the pending delay, not a delivery completion result
     * @throws RuntimeException if the delay cannot be scheduled
     */
    TaskHandle defer(UUID playerId, Duration delay, Runnable ready, Runnable unavailable);
}
