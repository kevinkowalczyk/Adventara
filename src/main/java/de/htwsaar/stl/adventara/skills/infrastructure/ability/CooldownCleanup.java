package de.htwsaar.stl.adventara.skills.infrastructure.ability;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerJoinedEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.skills.domain.ability.ActiveEffectService;
import de.htwsaar.stl.adventara.skills.domain.ability.cooldown.CooldownService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CooldownCleanup {

    private final ScheduledExecutorService scheduledExecutorService = Executors.newScheduledThreadPool(1);

    private final ActiveEffectService activeEffectService;
    private final CooldownService cooldownService;
    private final EventBus eventBus;

    private final Map<UUID, ScheduledFuture<?>> cooldownMap = new ConcurrentHashMap<>();
    private final Map<UUID, ScheduledFuture<?>> activeEffectMap = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @PreDestroy
    public void destroy() {
        eventBus.unregister(this);
        scheduledExecutorService.shutdown();
    }

    @Subscribe
    public void cleanup(PlayerLeftEvent event) {
        UUID playerId = event.getPlayer();

        Duration longestCooldown = activeEffectService.longestDuration(playerId);
        Duration longestActiveEffect = activeEffectService.longestDuration(playerId);

        ScheduledFuture<?> cooldownTask = scheduledExecutorService.schedule(
                () -> {
                    try {
                        cooldownService.remove(playerId);
                        log.info("Removed cooldowns for {}", playerId);
                    } catch (Exception e) {
                        log.error(
                                "Could not remove cooldown for {}",
                                playerId,
                                e
                        );
                    }
                },
                longestCooldown.toMillis(),
                TimeUnit.MILLISECONDS
        );

        ScheduledFuture<?> effectTask = scheduledExecutorService.schedule(
                () -> {
                    try {
                        activeEffectService.remove(playerId);
                        log.info("Removed active effects for {}", playerId);
                    } catch (Exception e) {
                        log.error(
                                "Could not remove active effects for {}",
                                playerId,
                                e
                        );
                    }
                },
                longestActiveEffect.toMillis(),
                TimeUnit.MILLISECONDS
        );

        cooldownMap.put(playerId, cooldownTask);
        activeEffectMap.put(playerId, effectTask);
    }

    @Subscribe
    public void cancel(PlayerJoinedEvent event) {
        ScheduledFuture<?> cooldownTask = cooldownMap.remove(event.getPlayer());
        ScheduledFuture<?> effectTask = activeEffectMap.remove(event.getPlayer());

        if (cooldownTask != null) {
            cooldownTask.cancel(true);
        }

        if (effectTask != null) {
            effectTask.cancel(true);
        }

    }
}
