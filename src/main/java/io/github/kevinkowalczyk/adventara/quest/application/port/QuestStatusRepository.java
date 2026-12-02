package io.github.kevinkowalczyk.adventara.quest.application.port;

import java.util.Collection;
import java.util.UUID;

/** Persists quest status rows outside the regular player save cycle. */
public interface QuestStatusRepository {

    /**
     * Inserts {@code LOCKED} rows for quests the player has no persisted status for yet.
     * Blocks on database I/O; callers must not invoke it from a gameplay thread.
     *
     * @param player player owning the rows; created if not persisted yet
     * @param questKeys stable keys of known quest definitions; unknown keys are skipped
     */
    void insertInitial(UUID player, Collection<String> questKeys);
}
