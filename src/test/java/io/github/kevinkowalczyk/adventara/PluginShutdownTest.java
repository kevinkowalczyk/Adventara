package io.github.kevinkowalczyk.adventara;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound.PlayerSessionEndParticipant;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

class PluginShutdownTest {

    private final PlayerDataPart first = mock(PlayerDataPart.class);
    private final PlayerDataPart second = mock(PlayerDataPart.class);
    private final PlayerSessionEndParticipant participant = mock(PlayerSessionEndParticipant.class);
    private final PluginShutdown shutdown = new PluginShutdown(List.of(first, second), List.of(participant));

    @Test
    void savesEveryPartAfterTheSessionWorkHasStarted() {
        // Arrange
        when(participant.beforeShutdownSave()).thenReturn(CompletableFuture.completedStage(null));

        // Act
        shutdown.preDestroy();

        // Assert
        var order = inOrder(participant, first, second);
        order.verify(participant).beforeShutdownSave();
        order.verify(first).saveAll();
        order.verify(second).saveAll();
    }

    @Test
    void savesTheRemainingPartsWhenOnePartFails() {
        // Arrange
        when(participant.beforeShutdownSave()).thenReturn(CompletableFuture.completedStage(null));
        doThrow(new IllegalStateException("save failed")).when(first).saveAll();

        // Act
        shutdown.preDestroy();

        // Assert
        verify(second).saveAll();
    }

    @Test
    void savesEvenWhenAParticipantThrows() {
        // Arrange
        doThrow(new IllegalStateException("outcomes failed")).when(participant).beforeShutdownSave();

        // Act
        shutdown.preDestroy();

        // Assert
        verify(first).saveAll();
        verify(second).saveAll();
    }

    @Test
    void savesEvenWhenAParticipantsStageFails() {
        // Arrange
        when(participant.beforeShutdownSave())
                .thenReturn(CompletableFuture.failedStage(new IllegalStateException("outcomes failed")));

        // Act
        shutdown.preDestroy();

        // Assert
        verify(first).saveAll();
        verify(second).saveAll();
    }
}
