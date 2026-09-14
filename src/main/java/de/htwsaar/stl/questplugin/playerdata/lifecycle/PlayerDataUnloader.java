package de.htwsaar.stl.questplugin.playerdata.lifecycle;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.PlayerLeftEvent;
import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerDataPersistenceService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PlayerDataUnloader {

    private final PlayerDataPersistenceService playerDataPersistenceService;
    private final EventBus eventBus;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    private void onPlayerLeave(PlayerLeftEvent event) {
        playerDataPersistenceService.saveAndRemove(event.getPlayer());
    }
}