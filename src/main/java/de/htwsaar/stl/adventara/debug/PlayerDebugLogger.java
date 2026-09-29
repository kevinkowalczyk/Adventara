package de.htwsaar.stl.adventara.debug;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlayerDebugLogger {

    private final EventBus eventBus;

    @PostConstruct
    void register() {
        eventBus.register(this);
    }

    @PreDestroy
    void unregister() {
        eventBus.unregister(this);
    }

    private volatile PlayerLoggingMode mode = PlayerLoggingMode.OFF;

    private final Set<UUID> enabledPlayers = ConcurrentHashMap.newKeySet();

    public void setMode(PlayerLoggingMode mode) {
        this.mode = java.util.Objects.requireNonNull(mode, "mode must not be null");
    }

    public boolean isEnabled(UUID playerId) {
        return switch (mode) {
            case OFF -> false;
            case SELECTED -> enabledPlayers.contains(playerId);
            case ALL -> true;
        };
    }

    public void enable(UUID player) {
        enabledPlayers.add(player);
    }

    public void disable(UUID player) {
        enabledPlayers.remove(player);
    }

    @Subscribe
    public void log(PlayerEvent event) {
        UUID playerId = event.getPlayer();

        if (!isEnabled(playerId)) {
            return;
        }

        Long correlationId = CorrelationContext.getCurrent();

        String description = event instanceof DebuggableEvent debuggableEvent
                ? debuggableEvent.debugDescription()
                : "";

        if (description.isBlank()) {
            log.info("Player debug event: player={}, correlation={}, event={}",
                    playerId,
                    correlationId,
                    event.getClass().getSimpleName()
            );
            return;
        }

        log.info(
                "Player debug event: player={}, correlation={}, event={}, details={}",
                playerId,
                correlationId,
                event.getClass().getSimpleName(),
                description
        );
    }
}
