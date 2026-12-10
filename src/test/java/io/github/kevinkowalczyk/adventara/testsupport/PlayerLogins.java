package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.playerdata.application.model.LoginResult;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Shortcuts for tests of other features that only need "a player is logged in".
 *
 * <p>Production loads during pre-login and goes online on join. These helpers go online first and
 * load afterwards, which is equivalent for code that only checks whether a login is current.
 * Tests of the login flow itself use {@link PlayerDataLifecycleFixture}.</p>
 */
public final class PlayerLogins {

    private PlayerLogins() {
    }

    /**
     * Starts a new login and puts the player in the world, without loading any data. A login that
     * is still online is ended first (without saving), like a reconnect.
     */
    public static PlayerLoadCoordinator.Session join(PlayerLoadCoordinator coordinator, UUID player) {
        // Refused while the player is online; then the old login ends first.
        Optional<PlayerLoadCoordinator.Session> started = coordinator.beginPendingSession(player);
        if (started.isEmpty()) {
            leave(coordinator, player);
            started = coordinator.beginPendingSession(player);
        }
        PlayerLoadCoordinator.Session session = started.orElseThrow();
        coordinator.activate(player);
        return session;
    }

    /**
     * Ends the player's current login like a logout, without saving. Returns that login.
     */
    public static PlayerLoadCoordinator.Session leave(PlayerLoadCoordinator coordinator, UUID player) {
        return coordinator.endSessionAndEnqueue(player, session -> CompletableFuture.completedFuture(null))
                .session();
    }

    /** Puts the player in the world and loads all player data parts for that login. */
    public static CompletableFuture<Boolean> joinAndLoad(
            PlayerLoadCoordinator coordinator,
            PlayerDataPersistenceService persistence,
            UUID player
    ) {
        return load(persistence, join(coordinator, player));
    }

    /** Loads the login's data without reconcile work; resolves to whether the data was applied. */
    public static CompletableFuture<Boolean> load(
            PlayerDataPersistenceService persistence,
            PlayerLoadCoordinator.Session session
    ) {
        return persistence.load(session, () -> { });
    }

    /**
     * Connects the player like production does: pre-login load, then join. The unlock after the
     * join runs through the context's {@code PlatformTaskScheduler}.
     */
    public static void login(PlayerLoginUseCase logins, UUID player) {
        if (logins.loadBeforeJoin(player) != LoginResult.LOADED) {
            throw new IllegalStateException("login of " + player + " did not load");
        }
        if (!logins.join(player)) {
            throw new IllegalStateException("login of " + player + " was abandoned before the join");
        }
    }
}
