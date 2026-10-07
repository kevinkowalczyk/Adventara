package de.htwsaar.stl.adventara.encounters.bukkit;

import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSessionState;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterService;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStartFeedback;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStartResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.springframework.stereotype.Component;

/** Reports platform deaths and departure without making the spawner depend on its own service. */
@Slf4j
@Component
@RequiredArgsConstructor
public class EncounterLifecycleListener implements Listener {
    private final EncounterService encounters;
    private final EncounterStartFeedback feedback;

    @EventHandler
    public void onEnemyDeath(EntityDeathEvent event) {
        encounters.enemyDefeated(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onEnemyRemoved(EntityRemoveEvent event) {
        if (event.getCause() == EntityRemoveEvent.Cause.DEATH) {
            return;
        }
        encounters.findSessionByEntity(event.getEntity().getUniqueId())
                .filter(session -> session.state() != EncounterSessionState.STOPPING)
                .ifPresent(session -> {
                    log.warn("Encounter {} interrupted: enemy {} removed ({})",
                            session.encounterId(), event.getEntity().getUniqueId(), event.getCause());
                    encounters.stop(session.id()).whenComplete((ignored, failure) -> {
                        if (failure != null) {
                            log.error("Cannot clean up interrupted encounter {}",
                                    session.encounterId(), failure);
                        }
                        feedback.send(session.playerId(), EncounterStartResult.ABORTED);
                    });
                });
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        encounters.findSessionsForPlayer(event.getPlayer().getUniqueId()).forEach(session ->
                encounters.stop(session.id()).whenComplete((ignored, failure) -> {
                    if (failure != null) {
                        log.error("Cannot clean up encounter {} after player departure",
                                session.encounterId(), failure);
                    }
                }));
    }
}
