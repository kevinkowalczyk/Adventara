package io.github.kevinkowalczyk.adventara.playerdata.domain.exception;

import java.util.UUID;

/** A player tried to connect while still being in the world with another connection. */
public class AlreadyOnlineException extends RuntimeException {

    public AlreadyOnlineException(UUID player) {
        super("Player " + player + " is already online");
    }
}
