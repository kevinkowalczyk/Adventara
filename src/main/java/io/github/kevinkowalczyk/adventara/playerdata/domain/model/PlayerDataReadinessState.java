package io.github.kevinkowalczyk.adventara.playerdata.domain.model;

/** Readiness of the active player-data generation for cache-backed guidance. */
public enum PlayerDataReadinessState {
    /** Player data or post-load eligibility checks are still running. */
    LOADING,

    /** Required player data is loaded and post-load eligibility checks completed. */
    READY,

    /** Loading or a required post-load operation failed for this generation. */
    FAILED,

    /** No active login generation exists for the player. */
    UNAVAILABLE
}
