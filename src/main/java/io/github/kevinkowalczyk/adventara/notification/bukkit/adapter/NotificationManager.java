package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationSession;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.GuidanceNotificationOutput;
import io.github.kevinkowalczyk.adventara.notification.application.port.inbound.NotificationCoordinator;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Schedules notification delivery in each recipient's owning execution context. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationManager implements GuidanceNotificationOutput {

    private final PlatformTaskScheduler taskScheduler;
    private final NotificationCoordinator coordinator;

    @Override
    public void enqueue(UUID playerId, Notification notification) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(notification, "notification");
        coordinator.enqueue(playerId, notification)
                .ifPresent(session -> dispatch(playerId, session));
    }

    public void clearPlayerNotifications(UUID playerId) {
        coordinator.clearPlayerNotifications(playerId);
    }

    @PreDestroy
    public void destroy() {
        coordinator.stop();
    }

    private void dispatch(UUID playerId, NotificationSession session) {
        if (!coordinator.isCurrent(playerId, session)) {
            return;
        }
        try {
            boolean accepted = taskScheduler.executeForPlayer(
                    playerId, () -> coordinator.deliverNext(playerId, session)
                            .ifPresent(delay -> scheduleContinuation(playerId, session, delay)));
            if (!accepted) {
                coordinator.discard(playerId, session);
            }
        } catch (RuntimeException exception) {
            coordinator.discard(playerId, session);
            log.warn("Could not schedule notifications for {}", playerId, exception);
        }
    }

    private void scheduleContinuation(
            UUID playerId, NotificationSession session, Duration delay) {
        if (!coordinator.isCurrent(playerId, session)) {
            return;
        }
        try {
            TaskHandle continuation = taskScheduler.scheduleAsync(
                    delay, () -> dispatch(playerId, session));
            coordinator.attachContinuation(playerId, session, continuation);
        } catch (RuntimeException exception) {
            coordinator.discard(playerId, session);
            log.warn("Could not schedule notification continuation for {}", playerId, exception);
        }
    }
}
