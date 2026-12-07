package io.github.kevinkowalczyk.adventara.playerdata.domain.exception;

import java.util.UUID;

/** A pending login lost to a newer connection of the same player or was given up meanwhile. */
public class LoginSupersededException extends RuntimeException {

    public LoginSupersededException(UUID player, long generation) {
        super("Login " + generation + " of player " + player + " is no longer pending");
    }
}
