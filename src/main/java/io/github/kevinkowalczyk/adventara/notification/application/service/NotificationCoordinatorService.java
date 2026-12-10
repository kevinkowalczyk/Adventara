package io.github.kevinkowalczyk.adventara.notification.application.service;

import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationDeliveryResult;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationSession;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.NotificationSender;
import io.github.kevinkowalczyk.adventara.notification.application.port.inbound.NotificationCoordinator;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Applies notification queue and sequence rules without scheduling platform work. */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationCoordinatorService implements NotificationCoordinator {

    private static final int MAX_PENDING_NOTIFICATIONS = 12;
    private static final Duration BETWEEN_NOTIFICATIONS = Duration.ofMillis(200);

    private final NotificationSender notificationSender;
    private final ConcurrentMap<UUID, PlayerNotifications> players = new ConcurrentHashMap<>();
    private final Object lifecycleLock = new Object();
    private volatile boolean stopped;

    @Override
    public Optional<NotificationSession> enqueue(UUID playerId, Notification notification) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(notification, "notification");
        while (true) {
            PlayerNotifications state;
            synchronized (lifecycleLock) {
                if (stopped) {
                    return Optional.empty();
                }
                state = players.computeIfAbsent(playerId, ignored -> new PlayerNotifications());
            }
            synchronized (state) {
                if (!isCurrent(playerId, state)) {
                    // Retry only when a naturally drained queue was removed during admission.
                    // Explicit leave/shutdown cleanup discards pending submissions.
                    if (state.drained && !stopped) {
                        continue;
                    }
                    return Optional.empty();
                }
                if (!state.queue.add(notification)) {
                    return Optional.empty();
                }
                if (state.processing) {
                    return Optional.empty();
                }
                state.processing = true;
                return Optional.of(state.session);
            }
        }
    }

    @Override
    public Optional<Duration> deliverNext(UUID playerId, NotificationSession session) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(session, "session");
        PlayerNotifications state = players.get(playerId);
        if (state == null) {
            return Optional.empty();
        }
        synchronized (state) {
            if (!isCurrent(playerId, state) || !state.session.equals(session)) {
                return Optional.empty();
            }
            state.continuation = null;
            Notification notification = state.queue.poll();
            if (notification == null) {
                state.drained = true;
                players.remove(playerId, state);
                return Optional.empty();
            }

            Duration delay = BETWEEN_NOTIFICATIONS;
            Duration displayDuration = notification.displayDuration();
            if (!displayDuration.isNegative()) {
                delay = delay.plus(displayDuration);
            }

            NotificationDeliveryResult result;
            try {
                result = notificationSender.send(playerId, notification);
                if (result == null) {
                    result = NotificationDeliveryResult.FAILED;
                }
            } catch (RuntimeException exception) {
                log.warn("Could not display notification for {}", playerId, exception);
                result = NotificationDeliveryResult.FAILED;
            }

            if (!isCurrent(playerId, state) || !state.session.equals(session)) {
                return Optional.empty();
            }
            if (result == NotificationDeliveryResult.UNAVAILABLE) {
                discardCurrent(playerId, state);
                return Optional.empty();
            }
            if (result == NotificationDeliveryResult.FAILED) {
                log.warn("Notification delivery failed for {}", playerId);
            }
            return Optional.of(delay);
        }
    }

    @Override
    public boolean isCurrent(UUID playerId, NotificationSession session) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(session, "session");
        PlayerNotifications state = players.get(playerId);
        return !stopped && state != null && state.session.equals(session);
    }

    @Override
    public void discard(UUID playerId, NotificationSession session) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(session, "session");
        PlayerNotifications state = players.get(playerId);
        if (state != null && state.session.equals(session) && players.remove(playerId, state)) {
            cancel(state);
        }
    }

    @Override
    public void attachContinuation(
            UUID playerId, NotificationSession session, TaskHandle continuation) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(continuation, "continuation");
        PlayerNotifications state = players.get(playerId);
        if (state == null) {
            continuation.cancel();
            return;
        }
        synchronized (state) {
            if (!isCurrent(playerId, state) || !state.session.equals(session)) {
                continuation.cancel();
            } else if (state.continuation != null) {
                // A late task must not replace the handle for a newer continuation.
                continuation.cancel();
            } else {
                state.continuation = continuation;
            }
        }
    }

    @Override
    public void clearPlayerNotifications(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        PlayerNotifications state;
        synchronized (lifecycleLock) {
            state = players.remove(playerId);
        }
        if (state != null) {
            cancel(state);
        }
    }

    @Override
    public void stop() {
        List<PlayerNotifications> pending;
        synchronized (lifecycleLock) {
            stopped = true;
            pending = List.copyOf(players.values());
            players.clear();
        }
        pending.forEach(this::cancel);
    }

    private void discardCurrent(UUID playerId, PlayerNotifications state) {
        // Remove only the sequence whose player callback observed an unavailable recipient.
        if (players.remove(playerId, state)) {
            state.queue.clear();
            if (state.continuation != null) {
                state.continuation.cancel();
                state.continuation = null;
            }
        }
    }

    private void cancel(PlayerNotifications state) {
        // Clear pending values and stop the timer associated with this exact session.
        synchronized (state) {
            state.queue.clear();
            if (state.continuation != null) {
                state.continuation.cancel();
                state.continuation = null;
            }
        }
    }

    private boolean isCurrent(UUID playerId, PlayerNotifications state) {
        // Object identity prevents callbacks from an earlier login touching a replacement state.
        return !stopped && players.get(playerId) == state;
    }

    private static final class PlayerNotifications {
        private final NotificationSession session = new NotificationSession(UUID.randomUUID());
        private final NotificationQueue queue = new NotificationQueue(MAX_PENDING_NOTIFICATIONS);
        private boolean processing;
        private boolean drained;
        private TaskHandle continuation;
    }
}
