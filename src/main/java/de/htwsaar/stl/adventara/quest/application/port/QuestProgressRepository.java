package de.htwsaar.stl.adventara.quest.application.port;

import java.util.UUID;
import java.util.concurrent.CompletionStage;

/** Persists quest progress outside the regular player save cycle. */
public interface QuestProgressRepository {

    /**
     * Deletes the persisted progress rows of one quest. The adapter performs the I/O on its own
     * executor, so the call returns immediately and may be made from a gameplay thread.
     *
     * @return stage completing after the rows were deleted, or exceptionally on database failure
     */
    CompletionStage<Void> delete(UUID player, String questKey);
}
