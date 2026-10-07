package de.htwsaar.stl.adventara.encounters.infrastructure.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterService;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Stops a departing player's encounters without coupling cleanup to Bukkit events. */
@Slf4j
@Component
@RequiredArgsConstructor
public class EncounterPlayerLifecycleListener {

    private final EventBus events;
    private final EncounterService encounters;

    @PostConstruct
    public void register() {
        events.register(this);
    }

    @PreDestroy
    public void unregister() {
        events.unregister(this);
    }

    @Subscribe
    public void onPlayerLeft(PlayerLeftEvent event) {
        encounters.findSessionsForPlayer(event.getPlayer()).forEach(session ->
                encounters.stop(session.id()).whenComplete((removed, failure) -> {
                    if (failure != null) {
                        log.error("Cannot clean up encounter {} after player departure (session {})",
                                session.encounterId(), session.id(), failure);
                    }
                }));
    }
}
