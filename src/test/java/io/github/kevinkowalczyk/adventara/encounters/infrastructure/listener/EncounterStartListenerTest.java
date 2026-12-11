package io.github.kevinkowalczyk.adventara.encounters.infrastructure.listener;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterStartUseCase;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EncounterStartListenerTest {
    private final EventBus events = new EventBus();
    private final EncounterStartUseCase starts = mock(EncounterStartUseCase.class);
    private final EncounterStartListener listener =
            new EncounterStartListener(mock(DomainEventSubscriptions.class), starts);
    private final EncounterStartRequestedEvent request = new EncounterStartRequestedEvent(
            UUID.randomUUID(), NpcId.of("farmer"), EncounterId.of("rescue"));

    @BeforeEach
    void setUp() {
        events.register(listener);
    }

    @AfterEach
    void tearDown() {
        events.unregister(listener);
    }

    @Nested
    class OnRequest {

        @Test
        void asksTheUseCaseToStartTheReferencedEncounter() {
            // Act
            events.post(request);

            // Assert
            verify(starts).requestStart(request.player(), request.npcId(), request.encounterId());
        }
    }

    @Nested
    class WhenUnregistered {

        @Test
        void ignoresDialogueRequests() {
            // Arrange
            events.unregister(listener);

            // Act
            events.post(request);

            // Assert
            verifyNoInteractions(starts);
        }
    }
}
