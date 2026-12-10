package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.shared.application.async.Futures;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PlayerDataUnloader {

    private final DomainEventSubscriptions eventSubscriptions;

    private final PlayerDataPersistenceService playerDataPersistenceService;
    private final Set<CompletableFuture<Void>> pendingSaves = ConcurrentHashMap.newKeySet();

    @PreDestroy
    public synchronized void awaitPendingSaves() {
        eventSubscriptions.unregister(this);
        Futures.allOf(pendingSaves)
                .orTimeout(30, TimeUnit.SECONDS)
                .exceptionally(ex -> {
                    log.warn("Not all player saves completed before shutdown", ex);
                    return null;
                })
                .join(); // Only gets called on Plugin-Shutdown, it's OK to block here
    }

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onPlayerLeave(PlayerLeftEvent event) {
        CompletableFuture<Void> future = playerDataPersistenceService.saveAndRemove(event.getPlayer());
        pendingSaves.add(future);

        future.whenComplete((result, ex) -> {
            pendingSaves.remove(future);
            if (ex != null) {
                log.error("Failed to save/remove player data for {}",
                        event.getPlayer(),
                        ex
                );
            }
        });
    }
}
