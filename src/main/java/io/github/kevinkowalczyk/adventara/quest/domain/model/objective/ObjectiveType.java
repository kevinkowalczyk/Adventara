package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

/** Explicit action required to advance a quest objective. */
public enum ObjectiveType {
    BLOCK_BREAK,
    ENTITY_KILL,
    COMPLETE_ENCOUNTER,
    DISCOVER_STRUCTURE,
    VISIT_LOCATION,
    TALK_TO_NPC,
    DELIVERY,
    CRAFT_ITEM
}
