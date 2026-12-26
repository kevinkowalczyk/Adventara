package io.github.kevinkowalczyk.adventara.playerdata.application.service;

import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerDataSaveUseCase;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Gives other features a save without access to the rest of the player-data lifecycle. */
@Service
@RequiredArgsConstructor
public class PlayerDataSaveService implements PlayerDataSaveUseCase {

    private final PlayerDataPersistenceService persistence;

    @Override
    public CompletionStage<Boolean> save(UUID player) {
        return persistence.save(player);
    }
}
