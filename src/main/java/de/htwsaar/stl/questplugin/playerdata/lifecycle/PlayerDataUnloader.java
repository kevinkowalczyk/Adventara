package de.htwsaar.stl.questplugin.playerdata.lifecycle;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.PlayerLeftEvent;
import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerDataPersistenceService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class PlayerDataUnloader {

    private final PlayerDataPersistenceService playerDataPersistenceService;
    private final EventBus eventBus;
    private final Set<CompletableFuture<Void>> pendingSaves = ConcurrentHashMap.newKeySet();

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @PreDestroy
    public void awaitPendingSaves() {
        eventBus.unregister(this);

        CompletableFuture.allOf(pendingSaves.toArray(new CompletableFuture[0]))
                .orTimeout(30, TimeUnit.SECONDS)
                .exceptionally(ex -> {
                    log.warn("Not all player saves completed before shutdown", ex);
                    return null;
                })
                .join(); // Only gets called on Plugin-Shutdown, it's OK to block here
    }

    @Subscribe
    private void onPlayerLeave(PlayerLeftEvent event) {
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