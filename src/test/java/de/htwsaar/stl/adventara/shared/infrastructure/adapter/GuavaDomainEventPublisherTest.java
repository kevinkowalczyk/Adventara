package de.htwsaar.stl.adventara.shared.infrastructure.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.shared.domain.DomainEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class GuavaDomainEventPublisherTest {

    private final List<Throwable> failures = new ArrayList<>();
    private final EventBus eventBus = new EventBus((failure, context) -> failures.add(failure));
    private final GuavaDomainEventPublisher publisher = new GuavaDomainEventPublisher(eventBus);

    @Test
    void publish_ShouldDeliverTheSameEventOnTheCallingThread() {
        // Arrange
        SampleEvent event = new SampleEvent("completed");
        List<SampleEvent> received = new ArrayList<>();
        List<Thread> threads = new ArrayList<>();
        eventBus.register(new Subscriber(value -> {
            received.add(value);
            threads.add(Thread.currentThread());
        }));

        // Act
        publisher.publish(event);

        // Assert
        assertThat(received).containsExactly(event);
        assertThat(received.getFirst()).isSameAs(event);
        assertThat(threads).containsExactly(Thread.currentThread());
    }

    @Test
    void publish_ShouldIsolateSubscriberFailureAndContinueDelivery() {
        // Arrange
        SampleEvent event = new SampleEvent("completed");
        IllegalStateException failure = new IllegalStateException("subscriber failed");
        List<SampleEvent> received = new ArrayList<>();
        eventBus.register(new Subscriber(value -> {
            throw failure;
        }));
        eventBus.register(new Subscriber(received::add));

        // Act
        assertThatCode(() -> publisher.publish(event)).doesNotThrowAnyException();

        // Assert
        assertThat(received).containsExactly(event);
        assertThat(failures).containsExactly(failure);
    }

    @Test
    void publish_ShouldPreserveQueuedReentrantDispatch() {
        // Arrange
        List<String> order = new ArrayList<>();
        eventBus.register(new Subscriber(event -> {
            if (event.name().equals("outer")) {
                order.add("outer started");
                publisher.publish(new SampleEvent("inner"));
                order.add("outer finished");
            } else {
                order.add("inner delivered");
            }
        }));

        // Act
        publisher.publish(new SampleEvent("outer"));

        // Assert
        assertThat(order).containsExactly("outer started", "outer finished", "inner delivered");
    }

    @Test
    void publish_ShouldRejectNullBeforeDispatch() {
        // Arrange
        List<SampleEvent> received = new ArrayList<>();
        eventBus.register(new Subscriber(received::add));

        // Act / Assert
        assertThatThrownBy(() -> publisher.publish(null)).isInstanceOf(NullPointerException.class);
        assertThat(received).isEmpty();
    }

    private record SampleEvent(String name) implements DomainEvent {}

    private static final class Subscriber {
        private final Consumer<SampleEvent> handler;

        private Subscriber(Consumer<SampleEvent> handler) {
            this.handler = handler;
        }

        @Subscribe
        public void onEvent(SampleEvent event) {
            handler.accept(event);
        }
    }
}
