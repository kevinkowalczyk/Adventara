package io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound;

import io.github.kevinkowalczyk.adventara.playerdata.application.model.PreparedLogin;
import io.github.kevinkowalczyk.adventara.playerdata.domain.exception.AlreadyOnlineException;
import io.github.kevinkowalczyk.adventara.playerdata.domain.exception.LoginSupersededException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Loads a player's data before the player enters the world.
 *
 * <p>Typical sequence of one connection:</p>
 * <pre>
 * pre-login   begin           reserve a pending login (fails if the player is still online)
 *             prepareLogin    load and reconcile; the caller waits with a timeout
 *             abandonPending  if the caller gives up or the login is denied later
 * join        join            continue the pending login in the world
 * </pre>
 *
 * <p>A pending login that never joins is abandoned automatically after a grace period.</p>
 */
public interface PlayerLoginUseCase {

    /**
     * Reserves a new pending login. Returns immediately and does not touch the database.
     *
     * <p>An older pending login of the same player is superseded: the newest connection wins.</p>
     *
     * @param player the connecting player
     * @return the login to pass to the other methods
     * @throws AlreadyOnlineException if the player is still in the world
     */
    PreparedLogin begin(UUID player);

    /**
     * Loads and reconciles the login's data. Blocks no thread itself.
     *
     * <p>On failure the login is abandoned already. On success the player has a grace period to
     * join before the login is abandoned.</p>
     *
     * @return completes once the data is ready for the join; fails with
     *         {@link LoginSupersededException} if a newer login or {@link #abandonPending} won,
     *         or with the load failure
     */
    CompletableFuture<Void> prepareLogin(PreparedLogin login);

    /**
     * Gives up the login if it is still pending and unloads whatever it loaded. Does nothing for a
     * login that already joined, ended or was superseded, so it is safe to call more than once.
     */
    void abandonPending(PreparedLogin login);

    /**
     * Continues the player's pending login after the player entered the world.
     *
     * @return {@code false} if there is no pending login to continue; the player then has no
     *         loaded data and must not stay on the server
     */
    boolean join(UUID player);
}
