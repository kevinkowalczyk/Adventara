package de.htwsaar.stl.questplugin.playerdata.scheduling;

import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerDataPersistenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PlayerDataAutosaveTask {

    private final PlayerDataPersistenceService persistenceService;

    @Scheduled(fixedDelay = 5 * 60 * 1000)
    public void save() {
        persistenceService.saveDirtyPlayers().join();
    }
}
