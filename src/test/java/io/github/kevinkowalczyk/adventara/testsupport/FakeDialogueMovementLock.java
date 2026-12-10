package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.dialogue.application.model.LockResult;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueMovementLock;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Set-backed movement lock whose next result can be preset. */
public final class FakeDialogueMovementLock implements DialogueMovementLock {
    private final Set<UUID> locked = new HashSet<>();
    private LockResult nextResult = LockResult.LOCKED;
    private int unlocks;

    public void nextResult(LockResult result) {
        nextResult = result;
    }

    public int unlocks() {
        return unlocks;
    }

    @Override
    public LockResult lock(UUID player) {
        if (nextResult == LockResult.LOCKED) {
            locked.add(player);
        }
        return nextResult;
    }

    @Override
    public boolean isLocked(UUID player) {
        return locked.contains(player);
    }

    @Override
    public void unlock(UUID player) {
        unlocks++;
        locked.remove(player);
    }
}
