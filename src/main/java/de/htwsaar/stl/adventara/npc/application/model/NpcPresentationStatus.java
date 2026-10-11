package de.htwsaar.stl.adventara.npc.application.model;

/** Distinguishes completed creation/removal from missing worlds and platform failures. */
public enum NpcPresentationStatus {
    CREATED,
    ALREADY_PRESENT,
    REMOVED,
    ALREADY_ABSENT,
    WORLD_UNAVAILABLE,
    FAILED
}
