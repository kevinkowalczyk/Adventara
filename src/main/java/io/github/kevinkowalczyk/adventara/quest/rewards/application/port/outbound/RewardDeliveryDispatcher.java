package io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound;

import java.util.UUID;

/** Starts a reward delivery only after the player's data, including the delivery itself, was stored. */
public interface RewardDeliveryDispatcher {

    /**
     * Saves the player's data and then runs the delivery in the player's owning context. Returns
     * without waiting for either.
     *
     * @param delivery hands the rewards out; runs only after the save succeeded, and is dropped if the
     *         player leaves after it was scheduled
     * @param notStarted runs instead, on any thread, when the save failed or the player is gone
     */
    void saveThenDeliver(UUID player, Runnable delivery, Runnable notStarted);
}
