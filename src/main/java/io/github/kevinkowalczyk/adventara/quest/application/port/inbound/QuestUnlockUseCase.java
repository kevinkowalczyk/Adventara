package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.Collection;
import java.util.UUID;

/**
 * Unlocks locked quests whose requirements are met by the player's current state. Dialogue quests
 * are never unlocked automatically. Publishes one unlock event per unlocked quest on the caller's
 * thread.
 */
public interface QuestUnlockUseCase {

    /** Checks every quest in the player's playable campaign scope. */
    void unlockEligible(UUID player);

    /**
     * Checks only the supplied quests, e.g. the quests of a campaign that just started, so quests
     * of other campaigns remain untouched.
     */
    void unlockEligible(UUID player, Collection<QuestId> questIds);
}
