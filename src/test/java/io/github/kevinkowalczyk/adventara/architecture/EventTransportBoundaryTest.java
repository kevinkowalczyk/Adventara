package io.github.kevinkowalczyk.adventara.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.EventBusBuilder;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.Test;

/** Verifies that the event transport boundary rejects concrete dependencies and permits ports. */
class EventTransportBoundaryTest {

    @Test
    void eventTransportRule_ShouldRejectDirectEventBusAccess() {
        var classes = new ClassFileImporter().importClasses(DirectBusConsumer.class);

        var result = PortsAndAdaptersRulesTest
                .concreteEventBusShouldOnlyBeUsedByItsAdaptersAndConfiguration.evaluate(classes);

        assertThat(result.hasViolation()).isTrue();
        assertThat(result.getFailureReport().toString()).contains(EventBus.class.getName());
    }

    @Test
    void eventTransportRule_ShouldRejectDirectBuilderAccess() {
        var classes = new ClassFileImporter().importClasses(DirectBuilderConsumer.class);

        var result = PortsAndAdaptersRulesTest
                .concreteEventBusShouldOnlyBeUsedByItsAdaptersAndConfiguration.evaluate(classes);

        assertThat(result.hasViolation()).isTrue();
        assertThat(result.getFailureReport().toString()).contains(EventBusBuilder.class.getName());
    }

    @Test
    void eventTransportRule_ShouldAllowPortsAndNativeSubscriberAnnotations() {
        var classes = new ClassFileImporter().importClasses(PortConsumer.class);

        var result = PortsAndAdaptersRulesTest
                .concreteEventBusShouldOnlyBeUsedByItsAdaptersAndConfiguration.evaluate(classes);

        assertThat(result.hasViolation()).isFalse();
    }

    private static final class DirectBusConsumer {
        void publish(DomainEvent event) {
            EventBus.getDefault().post(event);
        }
    }

    private static final class DirectBuilderConsumer {
        EventBusBuilder builder;
    }

    public static final class PortConsumer {
        void register(DomainEventSubscriptions subscriptions) {
            subscriptions.register(this);
        }

        void publish(DomainEventPublisher publisher, DomainEvent event) {
            publisher.publish(event);
        }

        @Subscribe
        public void onEvent(DomainEvent event) {
            // This fixture checks only dependency direction, not event processing.
        }
    }
}
