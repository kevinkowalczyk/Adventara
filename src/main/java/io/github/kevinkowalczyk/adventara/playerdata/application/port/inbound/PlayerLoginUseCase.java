package io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound;

import io.github.kevinkowalczyk.adventara.playerdata.application.model.LoginResult;
import java.util.UUID;

/**
 * Loads a player's data before the player enters the world.
 *
 * <p>Pre-login calls {@link #loadBeforeJoin}, which blocks until the data is loaded or the load
 * timeout passes. On anything other than {@link LoginResult#LOADED} the login is already given up
 * and cleaned up. On {@link LoginResult#LOADED} the player has a grace period to join; if the
 * player does not join in time, the login is given up automatically. This also covers logins that
 * another plugin denies after pre-login. Join continues the login in the world. The newest
 * connection of a player wins.</p>
 */
public interface PlayerLoginUseCase {

    /**
     * Loads and reconciles the player's data, blocking the calling thread up to the load timeout.
     *
     * @param player the connecting player
     * @return the outcome; anything other than {@link LoginResult#LOADED} means the login is
     *         already given up
     */
    LoginResult loadBeforeJoin(UUID player);

    /**
     * Continues the player's pending login after the player entered the world.
     *
     * @return {@code false} if there is no pending login to continue; the player then has no
     *         loaded data and must not stay on the server
     */
    boolean join(UUID player);
}
