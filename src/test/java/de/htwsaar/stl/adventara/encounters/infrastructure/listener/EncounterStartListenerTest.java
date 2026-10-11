package de.htwsaar.stl.adventara.encounters.infrastructure.listener;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterStartUseCase;
import de.htwsaar.stl.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EncounterStartListenerTest {
    private final EventBus events = new EventBus();
    private final EncounterStartUseCase starts = mock(EncounterStartUseCase.class);
    private final EncounterStartListener listener =
            new EncounterStartListener(mock(DomainEventSubscriptions.class), starts);
    private final EncounterStartRequestedEvent request = new EncounterStartRequestedEvent(
            UUID.randomUUID(), "farmer", "rescue");

    @BeforeEach
    void setUp() {
        events.register(listener);
    }

    @AfterEach
    void tearDown() {
        events.unregister(listener);
    }

    @Test
    void request_ShouldAskTheUseCaseToStartTheReferencedEncounter() {
        events.post(request);

        verify(starts).requestStart(request.player(), request.npcId(), request.encounterId());
    }

    @Test
    void unregisteredListener_ShouldIgnoreDialogueRequests() {
        events.unregister(listener);

        events.post(request);

        verifyNoInteractions(starts);
    }
}
