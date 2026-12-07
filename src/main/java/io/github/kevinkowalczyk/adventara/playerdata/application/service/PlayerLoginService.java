package io.github.kevinkowalczyk.adventara.playerdata.application.service;

import io.github.kevinkowalczyk.adventara.playerdata.application.model.PreparedLogin;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import io.github.kevinkowalczyk.adventara.playerdata.domain.exception.AlreadyOnlineException;
import io.github.kevinkowalczyk.adventara.playerdata.domain.exception.LoginSupersededException;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataLoader;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Runs load phases 1 and 2 of {@link PlayerDataLoader} during pre-login and continues with phase 3
 * on join.
 *
 * <p>Whatever goes wrong before the join (load failure, newer connection, timeout of the caller,
 * denied login, no join at all) ends in {@link #abandonPending}, which takes the login offline and
 * queues the unload behind its load.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlayerLoginService implements PlayerLoginUseCase {

    private final PlayerLoadCoordinator coordinator;
    private final PlayerDataPersistenceService persistence;
    private final PlayerDataLoader loader;

    @Override
    public PreparedLogin begin(UUID player) {
        PlayerLoadCoordinator.Session session = coordinator.beginPendingSession(player)
                .orElseThrow(() -> new AlreadyOnlineException(player));
        return new PreparedLogin(player, session.generation());
    }

    @Override
    public CompletableFuture<Void> prepareLogin(PreparedLogin login) {
        return persistence.load(toSession(login))
                .thenCompose(loaded -> loaded.applied()
                        ? loader.reconcile(loaded).thenApply(ignored -> loaded)
                        : superseded(login))
                // reconcile skips silently when the login lost the race meanwhile
                .thenCompose(loaded -> persistence.isCurrent(loaded)
                        ? CompletableFuture.<Void>completedFuture(null)
                        : superseded(login))
                .whenComplete((ignored, failure) -> {
                    if (failure != null) {
                        abandonPending(login);
                    } else {
                        loader.awaitJoin(() -> abandonPending(login));
                    }
                });
    }

    @Override
    public void abandonPending(PreparedLogin login) {
        PlayerLoadCoordinator.Session session = toSession(login);
        if (!coordinator.abandon(session)) {
            return;
        }
        persistence.unloadAbandoned(session).exceptionally(failure -> {
            log.error("Could not unload abandoned login of player {}", login.player(), failure);
            return null;
        });
    }

    @Override
    public boolean join(UUID player) {
        return loader.completeJoin(player).isPresent();
    }

    private static PlayerLoadCoordinator.Session toSession(PreparedLogin login) {
        return new PlayerLoadCoordinator.Session(login.player(), login.generation());
    }

    private static <T> CompletableFuture<T> superseded(PreparedLogin login) {
        return CompletableFuture.failedFuture(
                new LoginSupersededException(login.player(), login.generation()));
    }
}
