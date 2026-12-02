package io.github.kevinkowalczyk.adventara.dialogue.domain.session;

/** What a change of held keys means for a running conversation. */
public enum InputTransition {
    /** No key was newly pressed or the movement keys cancel each other out. */
    NONE,
    /** Select the previous choice. */
    MOVE_UP,
    /** Select the next choice. */
    MOVE_DOWN,
    /** Trigger the selected choice. */
    CONFIRM,
    /** End the conversation. */
    LEAVE
}
