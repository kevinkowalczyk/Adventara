package io.github.kevinkowalczyk.adventara.testsupport;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Isolates runtime tests from cache loading and persistence tests from live attacks. */
public final class EncounterTestSupport {
    private EncounterTestSupport() {
    }

    public static PlayerLoadCoordinator loadedPlayers() {
        PlayerLoadCoordinator coordinator = mock(PlayerLoadCoordinator.class);
        when(coordinator.currentSession(any(UUID.class))).thenAnswer(invocation ->
                Optional.of(new PlayerLoadCoordinator.Session(invocation.getArgument(0), 1)));
        when(coordinator.applyIfCurrent(any(), any())).thenAnswer(invocation -> {
            invocation.<Runnable>getArgument(1).run();
            return true;
        });
        return coordinator;
    }

    public static EncounterSessionTermination noActiveEncounters() {
        EncounterSessionTermination encounters = mock(EncounterSessionTermination.class);
        when(encounters.stopForPlayer(any(), org.mockito.ArgumentMatchers.anyLong()))
                .thenReturn(CompletableFuture.completedStage(null));
        when(encounters.shutdownSessions()).thenReturn(CompletableFuture.completedStage(null));
        return encounters;
    }
}
