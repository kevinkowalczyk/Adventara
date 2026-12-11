package io.github.kevinkowalczyk.adventara.skills.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerJoinedEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityStateRetention;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AbilityStateCleanupListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final PlatformTaskScheduler taskScheduler;

    private final AbilityStateRetention abilityState;

    private final Map<UUID, PendingCleanup> pending = new HashMap<>();

    public AbilityStateCleanupListener(
            PlatformTaskScheduler taskScheduler,
            AbilityStateRetention abilityState,
            DomainEventSubscriptions eventSubscriptions
    ) {
        this.eventSubscriptions = eventSubscriptions;
        this.taskScheduler = taskScheduler;
        this.abilityState = abilityState;
    }

    @PreDestroy
    public synchronized void destroy() {
        eventSubscriptions.unregister(this);
        pending.values().forEach(task -> task.future.cancel());
        pending.clear();
    }

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public synchronized void cleanup(PlayerLeftEvent event) {
        UUID playerId = event.getPlayer();
        cancelPending(playerId);

        Duration delay = abilityState.longestRemaining(playerId);

        PendingCleanup task = new PendingCleanup();
        pending.put(playerId, task);

        try {
            task.future = taskScheduler.scheduleAsync(
                    delay,
                    () -> removeExpiredPlayer(playerId, task)
            );
        } catch (RuntimeException exception) {
            pending.remove(playerId, task);
            throw exception;
        }
    }

    @Subscribe
    public synchronized void cancel(PlayerJoinedEvent event) {
        cancelPending(event.getPlayer());
    }

    private void cancelPending(UUID playerId) {
        PendingCleanup task = pending.remove(playerId);
        if (task != null) {
            task.future.cancel();
        }
    }

    private synchronized void removeExpiredPlayer(UUID playerId, PendingCleanup task) {
        // Canceled callbacks must not remove state belonging to a newer login or leave.
        if (!pending.remove(playerId, task)) {
            return;
        }

        abilityState.forget(playerId);
    }

    private static final class PendingCleanup {
        private TaskHandle future;
    }
}
