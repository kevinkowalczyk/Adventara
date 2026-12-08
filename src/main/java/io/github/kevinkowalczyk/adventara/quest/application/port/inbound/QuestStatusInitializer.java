package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

import java.util.UUID;

/** Creates initial statuses for playable quests a freshly loaded player does not know yet. */
public interface QuestStatusInitializer {

    /**
     * Persists and caches {@code LOCKED} for every playable quest without a cached status. Blocks on
     * database I/O and must run on the shared database worker after the cached statuses were applied.
     * Publishes no events; unlocking happens afterwards through the unlock use case.
     *
     * @param player loaded player
     */
    void initializeMissing(UUID player);
}
