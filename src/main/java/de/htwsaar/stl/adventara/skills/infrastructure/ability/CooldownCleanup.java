package de.htwsaar.stl.adventara.skills.infrastructure.ability;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.TaskHandle;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerJoinedEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.skills.application.port.ActiveAbilityEffectStore;
import de.htwsaar.stl.adventara.skills.domain.ability.cooldown.CooldownService;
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
public class CooldownCleanup {

    private final DomainEventSubscriptions eventSubscriptions;

    private final PlatformTaskScheduler taskScheduler;

    private final ActiveAbilityEffectStore activeEffectService;
    private final CooldownService cooldownService;

    private final Map<UUID, PendingCleanup> pending = new HashMap<>();

    public CooldownCleanup(
            PlatformTaskScheduler taskScheduler,
            ActiveAbilityEffectStore activeEffectService,
            CooldownService cooldownService,
            DomainEventSubscriptions eventSubscriptions
    ) {
        this.eventSubscriptions = eventSubscriptions;
        this.taskScheduler = taskScheduler;
        this.activeEffectService = activeEffectService;
        this.cooldownService = cooldownService;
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
        private TaskHandle future;
    }
}
