package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardDeliveryDispatcher;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.UUID;

/** Keeps deliveries waiting until the test decides how the save before them ends. */
public final class ManualRewardDeliveryDispatcher implements RewardDeliveryDispatcher {

    private record Waiting(Runnable delivery, Runnable notStarted) {
    }

    private final Queue<Waiting> waiting = new ArrayDeque<>();

    @Override
    public void saveThenDeliver(UUID player, Runnable delivery, Runnable notStarted) {
        waiting.add(new Waiting(delivery, notStarted));
    }

    /** A dispatcher for tests that do not care about the save: it succeeds at once. */
    public static RewardDeliveryDispatcher immediate() {
        return (player, delivery, notStarted) -> delivery.run();
    }

    public int waitingDeliveries() {
        return waiting.size();
    }

    public void saveSucceeds() {
        waiting.remove().delivery().run();
    }

    public void saveFails() {
        waiting.remove().notStarted().run();
    }
}
