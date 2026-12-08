package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.playerdata.application.model.LoginResult;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataLoadResult;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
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
        if (coordinator.isOnline(player)) {
            coordinator.endCurrentSession(player);
        }
        PlayerLoadCoordinator.Session session = coordinator.beginPendingSession(player)
                .orElseThrow();
        coordinator.activate(player);
        return session;
    }

    /** Puts the player in the world and loads all player data parts for that login. */
    public static CompletableFuture<PlayerDataLoadResult> joinAndLoad(
            PlayerLoadCoordinator coordinator,
            PlayerDataPersistenceService persistence,
            UUID player
    ) {
        return persistence.load(join(coordinator, player));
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
