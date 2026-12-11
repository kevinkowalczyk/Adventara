package io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound;

import io.github.kevinkowalczyk.adventara.dialogue.application.model.LockResult;
import java.util.UUID;

/** Keeps a player in place while a conversation runs. */
public interface DialogueMovementLock {
    LockResult lock(UUID player);

    boolean isLocked(UUID player);

    /** Releases the lock and restores the player's previous state; unknown players are ignored. */
    void unlock(UUID player);
}
