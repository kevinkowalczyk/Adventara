package io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.Test;

public class GreenrobotDomainEventPublisherTest {

    @Test
    void publish_ShouldDeliverSubtypeOnTheCallingThread() {
        EventBus eventBus = new EventBus();
        GreenrobotDomainEventPublisher publisher = new GreenrobotDomainEventPublisher(eventBus);
        BasicEvent event = new BasicEvent("sample");
        List<BasicEvent> received = new ArrayList<>();
        List<Thread> threads = new ArrayList<>();
        eventBus.register(new EventListener(received, threads));

        publisher.publish(event);

        assertThat(received).containsExactly(event);
        assertThat(threads).containsExactly(Thread.currentThread());
    }

    @Test
    void publish_ShouldQueueReentrantEventsUntilCurrentDispatchCompletes() {
        EventBus eventBus = new EventBus();
        GreenrobotDomainEventPublisher publisher = new GreenrobotDomainEventPublisher(eventBus);
        List<String> calls = new ArrayList<>();
        eventBus.register(new ReentrantListener(publisher, calls));

        publisher.publish(new BasicEvent("outer"));

        assertThat(calls).containsExactly("outer started", "outer finished", "inner delivered");
    }

    @Test
    void publish_ShouldRejectNullEvents() {
        GreenrobotDomainEventPublisher publisher =
                new GreenrobotDomainEventPublisher(new EventBus());

        assertThatThrownBy(() -> publisher.publish(null))
                .isInstanceOf(NullPointerException.class);
    }

    private record BasicEvent(String name) implements SampleEvent {}

    public interface SampleEvent extends io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent {}

    public static final class EventListener {
        private final List<BasicEvent> received;
        private final List<Thread> threads;

        private EventListener(List<BasicEvent> received, List<Thread> threads) {
            this.received = received;
            this.threads = threads;
        }

        @Subscribe
        public void onEvent(SampleEvent event) {
            if (event instanceof BasicEvent basicEvent) {
                received.add(basicEvent);
                threads.add(Thread.currentThread());
            }
        }
    }

    public static final class ReentrantListener {
        private final GreenrobotDomainEventPublisher publisher;
        private final List<String> calls;

        private ReentrantListener(GreenrobotDomainEventPublisher publisher, List<String> calls) {
            this.publisher = publisher;
            this.calls = calls;
        }

        @Subscribe
        public void onEvent(BasicEvent event) {
            if (event.name().equals("outer")) {
                calls.add("outer started");
                publisher.publish(new BasicEvent("inner"));
                calls.add("outer finished");
            } else {
                calls.add("inner delivered");
            }
        }
    }
}
