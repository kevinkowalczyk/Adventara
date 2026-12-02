package io.github.kevinkowalczyk.adventara.dialogue.application.model;

/** Outcome of locking a player's movement for a conversation. */
public enum LockResult {
    /** The player is locked, including when the lock was already held. */
    LOCKED,
    /** The player is not available any more; no conversation should start. */
    PLAYER_UNAVAILABLE,
    /** The player cannot be locked right now, for example while riding. */
    REFUSED
}
