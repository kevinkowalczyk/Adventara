package io.github.kevinkowalczyk.adventara.dialogue.domain.session;

/**
 * Movement keys held by a player at one moment, captured by the platform adapter.
 *
 * @param forward forward key held
 * @param backward backward key held
 * @param jump jump key held
 * @param sneak sneak key held
 */
public record DialogueInput(boolean forward, boolean backward, boolean jump, boolean sneak) {
    /** No key held. */
    public static final DialogueInput NONE = new DialogueInput(false, false, false, false);
}
