package io.github.kevinkowalczyk.adventara.testsupport;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.UUID;

/**
 * {@link TestPlatformTaskScheduler} whose player tasks wait for {@link #runPlayerTasks()}, like
 * tasks that run on the player's next tick.
 */
public class QueuedPlayerTaskScheduler extends TestPlatformTaskScheduler {

    private final Queue<Runnable> playerTasks = new ArrayDeque<>();
    private boolean rejectPlayerTasks;

    @Override
    public boolean executeForPlayer(UUID playerId, Runnable task) {
        if (rejectPlayerTasks) {
            return false;
        }
        playerTasks.add(task);
        return true;
    }

    /** Further player tasks are refused, as if the player had already disconnected. */
    public void rejectPlayerTasks() {
        rejectPlayerTasks = true;
    }

    public int queuedPlayerTasks() {
        return playerTasks.size();
    }

    public void runPlayerTasks() {
        while (!playerTasks.isEmpty()) {
            playerTasks.remove().run();
        }
    }
}
