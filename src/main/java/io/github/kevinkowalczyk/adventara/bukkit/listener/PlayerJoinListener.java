package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerJoinedEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Continues the login that {@link PlayerPreLoginListener} loaded. A player without a pending login
 * (it was abandoned, e.g. because the join took too long) has no data and is kicked.
 */
@Slf4j
@RequiredArgsConstructor
@org.springframework.stereotype.Component
public class PlayerJoinListener implements Listener {

    static final Component NO_DATA_MESSAGE =
            Component.text("Your data is not loaded. Please reconnect.");

    private final PlayerLoginUseCase logins;
    private final DomainEventPublisher eventPublisher;
    private final PlatformTaskScheduler taskScheduler;

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        if (!logins.join(playerId)) {
            log.warn("Player {} joined without a pending login; kicking", playerId);
            // Kicking inside the join event is unreliable; do it on the player's next tick.
            taskScheduler.executeForPlayer(playerId, () -> player.kick(NO_DATA_MESSAGE));
            return;
        }
        eventPublisher.publish(new PlayerJoinedEvent(playerId));
    }
}
