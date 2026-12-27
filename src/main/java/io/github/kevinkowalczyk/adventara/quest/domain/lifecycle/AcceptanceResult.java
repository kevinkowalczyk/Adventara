package io.github.kevinkowalczyk.adventara.quest.domain.lifecycle;

/** Outcome of accepting a quest through a dialogue choice. */
public enum AcceptanceResult {
    /** The quest was started; it is now active. */
    ACCEPTED,
    ALREADY_ACTIVE,
    ALREADY_READY,
    ALREADY_COMPLETED,
    /** The quest is locked and the player does not meet its requirements. */
    REQUIREMENTS_NOT_MET,
    QUEST_NOT_FOUND
}
