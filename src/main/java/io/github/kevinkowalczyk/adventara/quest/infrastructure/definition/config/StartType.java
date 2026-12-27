package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config;

/** How a player gets a quest. */
public enum StartType {
    /** Unlocked once its requirements are met, then accepted in the quest menu. */
    JOURNAL,
    /** Offered in the quest menu of an NPC, where one click unlocks and accepts it. */
    NPC,
    /** Accepted only through a dialogue answer, which does not check the requirements. */
    DIALOGUE
}
