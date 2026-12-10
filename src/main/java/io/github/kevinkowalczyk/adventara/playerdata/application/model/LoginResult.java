package io.github.kevinkowalczyk.adventara.playerdata.application.model;

/** Outcome of blocking on a player's data load during pre-login. */
public enum LoginResult {

    /** The data is loaded and the player may join within the grace period. */
    LOADED,

    /** The player is still in the world with another connection, so this login was refused. */
    ALREADY_ONLINE,

    /** The load failed, or a newer connection or an abandon won before it completed. */
    FAILED,

    /** The load did not complete within the load timeout. */
    TIMED_OUT
}
