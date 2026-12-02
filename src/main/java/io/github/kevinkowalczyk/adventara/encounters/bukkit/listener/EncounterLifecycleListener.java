package io.github.kevinkowalczyk.adventara.encounters.bukkit.listener;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionControl;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.springframework.stereotype.Component;

/** Reports enemy removal and player death to the platform-independent session lifecycle. */
@Slf4j
@Component
@RequiredArgsConstructor
public class EncounterLifecycleListener implements Listener {
    private final EncounterSessionControl control;
    private final EncounterSessionQuery sessions;

    @EventHandler
    public void onEnemyDeath(EntityDeathEvent event) {
        control.enemyDefeated(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onEnemyRemoved(EntityRemoveEvent event) {
        if (event.getCause() == EntityRemoveEvent.Cause.DEATH) {
            return;
        }
        control.enemyRemoved(event.getEntity().getUniqueId(), event.getCause().name());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        sessions.findSessionsForPlayer(event.getEntity().getUniqueId()).forEach(session ->
                control.stop(session.id()).whenComplete((ignored, failure) -> {
                    if (failure != null) {
                        log.error("Cannot clean up encounter {} after player death",
                                session.encounterId(), failure);
                    }
                }));
    }
}
