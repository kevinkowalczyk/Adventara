package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.CampaignNotificationScheduler;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Owns delayed player-context dispatch for campaign transition feedback. */
@Component
@RequiredArgsConstructor
@Slf4j
public class BukkitCampaignNotificationScheduler implements CampaignNotificationScheduler {

    private final PlatformTaskScheduler scheduler;

    @Override
    public TaskHandle defer(UUID playerId, Duration delay, Runnable ready, Runnable unavailable) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(delay, "delay");
        Objects.requireNonNull(ready, "ready");
        Objects.requireNonNull(unavailable, "unavailable");
        return scheduler.scheduleAsync(delay, () -> dispatch(playerId, ready, unavailable));
    }

    /** Queues recipient-owned work and reports rejected dispatch outside platform internals. */
    private void dispatch(UUID playerId, Runnable ready, Runnable unavailable) {
        boolean accepted;
        try {
            accepted = scheduler.executeForPlayer(playerId, ready);
        } catch (RuntimeException exception) {
            log.warn("Cannot dispatch campaign feedback for {}", playerId, exception);
            accepted = false;
        }
        if (!accepted) {
            unavailable.run();
        }
    }
}
