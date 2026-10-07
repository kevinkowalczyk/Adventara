package de.htwsaar.stl.adventara.encounters.domain.service;

/** STARTED confirms the initial wave; failed or aborted starts have finished their cleanup. */
public enum EncounterStartResult {
    STARTED,
    UNKNOWN_ENCOUNTER,
    ALREADY_RUNNING,
    FAILED,
    ABORTED
}
