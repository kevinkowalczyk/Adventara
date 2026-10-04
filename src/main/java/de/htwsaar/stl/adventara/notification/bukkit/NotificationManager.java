package de.htwsaar.stl.adventara.notification.bukkit;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.TaskHandle;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Serial delivery per player, with independent queues for concurrently ticking regions. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationManager {

    private static final int MAX_PENDING_NOTIFICATIONS = 12;
    private static final Duration BETWEEN_NOTIFICATIONS = Duration.ofMillis(200);

    private final PlatformTaskScheduler taskScheduler;
    private final NotificationSender notificationSender;
    private final ConcurrentMap<UUID, PlayerNotifications> players = new ConcurrentHashMap<>();
    private final Object lifecycleLock = new Object();
    private volatile boolean stopped;

    public void enqueue(UUID playerId, Notification notification) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(notification, "notification");
        while (true) {
            PlayerNotifications state;
            boolean start;
            synchronized (lifecycleLock) {
                if (stopped) {
                    return;
                }
                state = players.computeIfAbsent(playerId, ignored -> new PlayerNotifications());
            }
            synchronized (state) {
                if (!isCurrent(playerId, state)) {
                    // Retry only when a naturally drained queue was removed during admission.
                    // Explicit leave/shutdown cleanup must discard already pending submissions.
                    if (state.drained && !stopped) {
                        continue;
                    }
                    return;
                }
                if (!state.queue.add(notification)) {
                    return;
                }
                start = !state.processing;
                state.processing = true;
            }
            if (start) {
                // Paper executes this on the next entity tick, collecting the current event burst.
                dispatch(playerId, state);
            }
            return;
        }
    }

    public void clearPlayerNotifications(UUID playerId) {
        PlayerNotifications state;
        synchronized (lifecycleLock) {
            state = players.remove(playerId);
        }
        if (state != null) {
            cancel(state);
        }
    }

    @PreDestroy
    public void destroy() {
        List<PlayerNotifications> pending;
        synchronized (lifecycleLock) {
            stopped = true;
            pending = List.copyOf(players.values());
            players.clear();
        }
        pending.forEach(this::cancel);
    }

    private void cancel(PlayerNotifications state) {
        synchronized (state) {
            state.queue.clear();
            if (state.continuation != null) {
                state.continuation.cancel();
                state.continuation = null;
            }
        }
    }

    private void dispatch(UUID playerId, PlayerNotifications state) {
        synchronized (state) {
            if (!isCurrent(playerId, state)) {
                return;
            }
            try {
                if (!taskScheduler.executeForPlayer(playerId, () -> showNext(playerId, state))) {
                    players.remove(playerId, state);
                }
            } catch (RuntimeException exception) {
                players.remove(playerId, state);
                log.warn("Could not schedule notifications for {}", playerId, exception);
            }
        }
    }

    private void showNext(UUID playerId, PlayerNotifications state) {
        synchronized (state) {

            if (!isCurrent(playerId, state)) {
                return;
            }

            state.continuation = null;
            Notification notification = state.queue.poll();

            if (notification == null) {
                state.drained = true;
                players.remove(playerId, state);
                return;
            }

            Duration delay = BETWEEN_NOTIFICATIONS;
            try {
                Duration displayDuration = notification.displayDuration();
                if (!displayDuration.isNegative()) {
                    delay = delay.plus(displayDuration);
                }
                if (!notificationSender.send(playerId, notification)) {
                    players.remove(playerId, state);
                    return;
                }
            } catch (RuntimeException exception) {
                log.warn("Could not display notification for {}", playerId, exception);
            }

            if (!isCurrent(playerId, state)) {
                return;
            }
            try {
                // Async only measures elapsed time; all actual delivery returns to the player context.
                state.continuation = taskScheduler.scheduleAsync(delay, () -> dispatch(playerId, state));
            } catch (RuntimeException exception) {
                players.remove(playerId, state);
                log.warn("Could not schedule notification continuation for {}", playerId, exception);
            }
        }
    }

    private boolean isCurrent(UUID playerId, PlayerNotifications state) {
        return !stopped && players.get(playerId) == state;
    }

    private static final class PlayerNotifications {
        private final NotificationQueue queue = new NotificationQueue(MAX_PENDING_NOTIFICATIONS);
        private boolean processing;
        private boolean drained;
        private TaskHandle continuation;
    }
}
