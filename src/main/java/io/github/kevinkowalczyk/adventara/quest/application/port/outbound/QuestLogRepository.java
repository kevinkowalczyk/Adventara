package io.github.kevinkowalczyk.adventara.quest.application.port.outbound;

import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Gives access to the live quest log of each loaded player. Calls are synchronous, in-memory and
 * safe from any thread. A log changed by the application must be reported through {@link #changed}
 * so the next save persists it.
 */
public interface QuestLogRepository {

    /**
     * @return the live log of the player; a player without cached statuses gets an empty log that is
     *         registered, so writes to it are kept. Use {@link #find} for reads that must not register.
     */
    QuestLog of(UUID player);

    /** @return the live log of the player, or empty when the player's statuses are not cached */
    Optional<QuestLog> find(UUID player);

    /** @return the live logs of all loaded players */
    List<QuestLog> loaded();

    /** Marks the player's data dirty after a change to the log. */
    void changed(QuestLog log);
}
