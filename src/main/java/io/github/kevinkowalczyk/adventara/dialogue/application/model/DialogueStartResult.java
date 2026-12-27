package io.github.kevinkowalczyk.adventara.dialogue.application.model;

/** Outcome of asking an NPC for a conversation. */
public enum DialogueStartResult {
    /** The conversation is running and its first node is shown. */
    STARTED,
    /** A dialogue is available, but the player is unavailable or cannot be locked; nothing was opened. */
    BLOCKED,
    /** The NPC has no available dialogue, so the caller can open the quest menu instead. */
    NO_DIALOGUE
}
