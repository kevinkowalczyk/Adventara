package io.github.kevinkowalczyk.adventara.playerdata.application.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Handle of one pending login, returned by
 * {@link io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase#begin}.
 *
 * @param player the connecting player
 * @param generation identifies this exact login; a later connection of the same player gets a
 *                   higher one
 */
public record PreparedLogin(UUID player, long generation) {

    public PreparedLogin {
        Objects.requireNonNull(player, "player");
    }
}
