package io.github.kevinkowalczyk.adventara.encounters.application.model;

/** STARTED confirms the initial wave; failed or aborted starts have finished their cleanup. */
public enum EncounterStartResult {
    STARTED,
    UNKNOWN_ENCOUNTER,
    ALREADY_RUNNING,
    FAILED,
    ABORTED
}
