package io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.bootstrap.config.AppConfig;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterStartUseCase;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.listener.EncounterStartListener;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.event.AdventaraSubscriberIndex;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Test;

class GreenrobotSubscriberIndexTest {

    @Test
    void resolvesProductionSubscriberMethods() {
        // Arrange
        EventBus eventBus = new AppConfig().eventBus();
        AdventaraSubscriberIndex index = new AdventaraSubscriberIndex();
        EncounterStartListener listener = new EncounterStartListener(
                mock(DomainEventSubscriptions.class),
                mock(EncounterStartUseCase.class));

        // Act
        eventBus.register(listener);

        // Assert
        assertThat(eventBus.hasSubscriberForEvent(EncounterStartRequestedEvent.class)).isTrue();
        assertThat(index.getSubscriberInfo(EncounterStartListener.class)).isNotNull();
    }
}
