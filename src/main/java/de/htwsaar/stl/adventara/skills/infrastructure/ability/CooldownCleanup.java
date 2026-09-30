package de.htwsaar.stl.adventara.skills.infrastructure.ability;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerJoinedEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.skills.domain.ability.ActiveEffectService;
import de.htwsaar.stl.adventara.skills.domain.ability.cooldown.CooldownService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Qualifier;

import java.time.Duration;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.*;

@Slf4j
@Service
public class CooldownCleanup {

    private final ScheduledExecutorService scheduledExecutorService;

    private final ActiveEffectService activeEffectService;
    private final CooldownService cooldownService;
    private final EventBus eventBus;

    private final Map<UUID, PendingCleanup> pending = new HashMap<>();

    public CooldownCleanup(
            @Qualifier("abilityCleanupExecutor") ScheduledExecutorService scheduledExecutorService,
            ActiveEffectService activeEffectService,
            CooldownService cooldownService,
            EventBus eventBus
    ) {
        this.scheduledExecutorService = scheduledExecutorService;
        this.activeEffectService = activeEffectService;
        this.cooldownService = cooldownService;
        this.eventBus = eventBus;
    }

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @PreDestroy
    public synchronized void destroy() {
        eventBus.unregister(this);
        pending.values().forEach(task -> task.future.cancel(false));
        pending.clear();
    }

    @Subscribe
    public synchronized void cleanup(PlayerLeftEvent event) {
        UUID playerId = event.getPlayer();
        cancelPending(playerId);

        Duration longestCooldown = cooldownService.longestDuration(playerId);
        Duration longestActiveEffect = activeEffectService.longestDuration(playerId);

        Duration delay = longestCooldown.compareTo(longestActiveEffect) >= 0
                ? longestCooldown
                : longestActiveEffect;

        if (delay.isNegative()) {
            delay = Duration.ZERO;
        }

        PendingCleanup task = new PendingCleanup();
        pending.put(playerId, task);

        try {
            task.future = scheduledExecutorService.schedule(
                    () -> removeExpiredPlayer(playerId, task), delay.toNanos(), TimeUnit.NANOSECONDS);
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
            task.future.cancel(false);
        }
    }

    private synchronized void removeExpiredPlayer(UUID playerId, PendingCleanup task) {
        // Cancelled callbacks must not remove state belonging to a newer login or leave.
        if (!pending.remove(playerId, task)) {
            return;
        }
        try {
            cooldownService.remove(playerId);
        } catch (Exception exception) {
            log.error("Could not remove cooldowns for {}", playerId, exception);
        }
        try {
            activeEffectService.remove(playerId);
        } catch (Exception exception) {
            log.error("Could not remove active effects for {}", playerId, exception);
        }
    }

    private static final class PendingCleanup {
        private ScheduledFuture<?> future;
    }
}
