package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import java.time.Duration;
import org.bukkit.entity.Player;

/** Bukkit-specific output prepared for a recipient-context handoff. */
public interface RenderedNotification {

    /**
     * Sends output while already running in the recipient's execution context.
     *
     * @param player online recipient owned by the caller's current scheduler context
     */
    void send(Player player);

    /**
     * Returns the adapter's rendered display-time value, which must agree with the neutral request.
     *
     * @return reserved duration used by presentation regression checks
     */
    Duration displayDuration();

    /**
     * Returns the priority represented by this rendered output; coordination uses the neutral value.
     *
     * @return queue priority represented by this rendering
     */
    NotificationPriority priority();
}
