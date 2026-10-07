package de.htwsaar.stl.adventara.encounters.domain.model.session;

/** A reservation remains held in every state, until all session entities have been removed. */
public enum EncounterSessionState {
    STARTING,
    WAITING,
    RUNNING,
    STOPPING
}
