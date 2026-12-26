package io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound;

import java.util.UUID;
import java.util.concurrent.CompletionStage;

/** Saves a player outside the autosave, for work that may only start once the current state is stored. */
public interface PlayerDataSaveUseCase {

    /**
     * Queues a save of all cached data of the player. It contains every change made before this call.
     * The call does not block and may come from any thread.
     *
     * @return whether everything was stored; {@code false} or a failure means that at least a part was not,
     *         and the player stays marked for the next save. Completes on the database worker, so callbacks
     *         must be short and must not touch platform state
     */
    CompletionStage<Boolean> save(UUID player);
}
