package io.github.kevinkowalczyk.adventara.playerdata.application.service;

import io.github.kevinkowalczyk.adventara.playerdata.application.model.LoginResult;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataLoader;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Runs load phases 1 and 2 of {@link PlayerDataLoader} during pre-login and continues with phase 3
 * on join.
 *
 * <p>Pre-login starts a session, loads and reconciles the data, and waits with a timeout. Any
 * failure, timeout, interrupt or newer connection gives the login up right away. Otherwise the
 * join grace period is started through {@link PlayerDataLoader#awaitJoin}. Join runs phase 3.</p>
 */
@Slf4j
@Service
public class PlayerLoginService implements PlayerLoginUseCase {

    /** Stays well below the client's and proxies' login timeout of about 30 seconds. */
    static final Duration LOAD_TIMEOUT = Duration.ofSeconds(10);

    private final PlayerLoadCoordinator coordinator;
    private final PlayerDataPersistenceService persistence;
    private final PlayerDataLoader loader;
    private final Duration loadTimeout;

    @Autowired
    public PlayerLoginService(PlayerLoadCoordinator coordinator,
                              PlayerDataPersistenceService persistence,
                              PlayerDataLoader loader) {
        this(coordinator, persistence, loader, LOAD_TIMEOUT);
    }

    /** Lets tests use a short timeout. */
    PlayerLoginService(PlayerLoadCoordinator coordinator,
                       PlayerDataPersistenceService persistence,
                       PlayerDataLoader loader,
                       Duration loadTimeout) {
        this.coordinator = coordinator;
        this.persistence = persistence;
        this.loader = loader;
        this.loadTimeout = loadTimeout;
    }

    @Override
    public LoginResult loadBeforeJoin(UUID player) {
        Optional<PlayerLoadCoordinator.Session> started = coordinator.beginPendingSession(player);
        if (started.isEmpty()) {
            return LoginResult.ALREADY_ONLINE;
        }
        PlayerLoadCoordinator.Session session = started.get();
        LoginResult result = awaitLoad(session);
        if (result == LoginResult.LOADED) {
            loader.awaitJoin(() -> abandon(session));
        } else {
            // The load may still be running; abandoning queues the unload behind it.
            abandon(session);
        }
        return result;
    }

    @Override
    public boolean join(UUID player) {
        return loader.completeJoin(player).isPresent();
    }

    private LoginResult awaitLoad(PlayerLoadCoordinator.Session session) {
        try {
            return load(session).get(loadTimeout.toMillis(), TimeUnit.MILLISECONDS)
                    ? LoginResult.LOADED
                    : LoginResult.FAILED; // a newer connection or abandon won meanwhile
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return LoginResult.FAILED;
        } catch (ExecutionException | CancellationException e) {
            log.warn("Could not load data of player {}", session.player(), e);
            return LoginResult.FAILED;
        } catch (TimeoutException e) {
            log.warn("Loading data of player {} took longer than {}", session.player(), loadTimeout);
            return LoginResult.TIMED_OUT;
        }
    }

    /** Completes with whether the loaded data still belongs to this login. */
    private CompletableFuture<Boolean> load(PlayerLoadCoordinator.Session session) {
        return persistence.load(session).thenCompose(loaded -> loaded.applied()
                // reconcile skips silently when the login lost the race meanwhile
                ? loader.reconcile(loaded).thenApply(ignored -> persistence.isCurrent(loaded))
                : CompletableFuture.completedFuture(false));
    }

    /** Gives up the login if it is still pending; a joined or superseded login is left alone. */
    private void abandon(PlayerLoadCoordinator.Session session) {
        if (!coordinator.abandon(session)) {
            return;
        }
        persistence.unloadAbandoned(session).exceptionally(failure -> {
            log.error("Could not unload abandoned login of player {}", session.player(), failure);
            return null;
        });
    }
}
