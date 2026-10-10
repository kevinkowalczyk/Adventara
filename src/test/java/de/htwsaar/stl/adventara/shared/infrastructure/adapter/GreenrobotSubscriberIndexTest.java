package de.htwsaar.stl.adventara.shared.infrastructure.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import de.htwsaar.stl.adventara.bootstrap.config.AppConfig;
import de.htwsaar.stl.adventara.encounters.application.port.EncounterStartFeedback;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterService;
import de.htwsaar.stl.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import de.htwsaar.stl.adventara.encounters.infrastructure.listener.EncounterStartListener;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.event.AdventaraSubscriberIndex;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Test;

class GreenrobotSubscriberIndexTest {

    @Test
    void generatedIndex_ShouldResolveProductionSubscriberMethods() {
        EventBus eventBus = new AppConfig().eventBus();
        AdventaraSubscriberIndex index = new AdventaraSubscriberIndex();
        EncounterStartListener listener = new EncounterStartListener(
                mock(DomainEventSubscriptions.class),
                mock(EncounterService.class), mock(EncounterStartFeedback.class));

        eventBus.register(listener);

        assertThat(eventBus.hasSubscriberForEvent(EncounterStartRequestedEvent.class)).isTrue();
        assertThat(index.getSubscriberInfo(EncounterStartListener.class)).isNotNull();
    }
}
