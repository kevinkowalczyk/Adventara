package io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.SubscriberExceptionEvent;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class GreenrobotDomainEventSubscriptionsTest {

    @Nested
    class Register {

        @Test
        void isIdempotent() {
            // Arrange
            EventBus eventBus = new EventBus();
            GreenrobotDomainEventSubscriptions subscriptions =
                    new GreenrobotDomainEventSubscriptions(eventBus);
            List<SampleEvent> received = new ArrayList<>();
            Listener listener = new Listener(received);

            // Act
            subscriptions.register(listener);
            subscriptions.register(listener);
            eventBus.post(new SampleEvent("before-close"));
            subscriptions.unregister(listener);
            subscriptions.unregister(listener);
            eventBus.post(new SampleEvent("after-close"));

            // Assert
            assertThat(received).hasSize(1);
        }

        @Test
        void isolatesSubscriberFailuresAndContinuesDispatch() {
            // Arrange
            List<SampleEvent> received = new ArrayList<>();
            List<Throwable> failures = new ArrayList<>();
            EventBus eventBus = new EventBus();
            eventBus.register(new ExceptionListener(failures));
            GreenrobotDomainEventSubscriptions subscriptions =
                    new GreenrobotDomainEventSubscriptions(eventBus);
            subscriptions.register(new FailingListener());
            subscriptions.register(new Listener(received));

            // Act
            eventBus.post(new SampleEvent("failure-isolation"));

            // Assert
            assertThat(received).hasSize(1);
            assertThat(failures).hasSize(1)
                    .first()
                    .isInstanceOf(IllegalStateException.class)
                    .extracting(Throwable::getMessage)
                    .isEqualTo("subscriber failure");
        }

        @Test
        void rejectsNullListener() {
            // Arrange
            GreenrobotDomainEventSubscriptions subscriptions =
                    new GreenrobotDomainEventSubscriptions(new EventBus());

            // Act & Assert
            org.assertj.core.api.Assertions.assertThatNullPointerException()
                    .isThrownBy(() -> subscriptions.register(null));
        }
    }

    @Nested
    class Unregister {

        @Test
        void allowsTheSameListenerToBeRegisteredAgain() {
            // Arrange
            EventBus eventBus = new EventBus();
            GreenrobotDomainEventSubscriptions subscriptions =
                    new GreenrobotDomainEventSubscriptions(eventBus);
            List<SampleEvent> received = new ArrayList<>();
            Listener listener = new Listener(received);

            // Act
            subscriptions.register(listener);
            subscriptions.unregister(listener);
            subscriptions.register(listener);
            eventBus.post(new SampleEvent("registered-again"));

            // Assert
            assertThat(received).hasSize(1);
        }

        @Test
        void suppressesNestedQueuedDelivery() {
            // Arrange
            EventBus eventBus = new EventBus();
            GreenrobotDomainEventPublisher publisher = new GreenrobotDomainEventPublisher(eventBus);
            GreenrobotDomainEventSubscriptions subscriptions =
                    new GreenrobotDomainEventSubscriptions(eventBus);
            List<String> calls = new ArrayList<>();
            CloseDuringNestedPublishListener listener =
                    new CloseDuringNestedPublishListener(publisher, calls);
            listener.subscriptions = subscriptions;
            subscriptions.register(listener);

            // Act
            publisher.publish(new SampleEvent("outer"));

            // Assert
            assertThat(calls).containsExactly("outer started", "outer finished");
        }
    }

    @Nested
    class Publish {

        @Test
        void allowsConcurrentCallsIntoOneNativeSubscriber() throws Exception {
            // Arrange
            EventBus eventBus = new EventBus();
            GreenrobotDomainEventSubscriptions subscriptions =
                    new GreenrobotDomainEventSubscriptions(eventBus);
            CountDownLatch firstStarted = new CountDownLatch(1);
            CountDownLatch bothStarted = new CountDownLatch(2);
            AtomicInteger activeCalls = new AtomicInteger();
            AtomicInteger maxConcurrentCalls = new AtomicInteger();
            subscriptions.register(new ConcurrentListener(firstStarted, bothStarted,
                    activeCalls, maxConcurrentCalls));
            var executor = Executors.newFixedThreadPool(2);

            // Act
            try {
                var first = executor.submit(() -> eventBus.post(new SampleEvent("first")));
                assertThat(firstStarted.await(5, TimeUnit.SECONDS)).isTrue();
                var second = executor.submit(() -> eventBus.post(new SampleEvent("second")));
                assertThat(bothStarted.await(5, TimeUnit.SECONDS)).isTrue();
                first.get(5, TimeUnit.SECONDS);
                second.get(5, TimeUnit.SECONDS);
            } finally {
                executor.shutdownNow();
                executor.awaitTermination(5, TimeUnit.SECONDS);
            }

            // Assert
            assertThat(maxConcurrentCalls).hasValue(2);
        }
    }

    private record SampleEvent(String name) implements DomainEvent {}

    public static final class Listener {
        private final List<SampleEvent> received;

        private Listener(List<SampleEvent> received) {
            this.received = received;
        }

        @Subscribe
        public void onEvent(SampleEvent event) {
            received.add(event);
        }
    }

    public static final class FailingListener {
        @Subscribe
        public void onEvent(SampleEvent event) {
            throw new IllegalStateException("subscriber failure");
        }
    }

    public static final class ExceptionListener {
        private final List<Throwable> failures;

        private ExceptionListener(List<Throwable> failures) {
            this.failures = failures;
        }

        @Subscribe
        public void onSubscriberException(SubscriberExceptionEvent event) {
            failures.add(event.throwable);
        }
    }

    public static final class CloseDuringNestedPublishListener {
        private final GreenrobotDomainEventPublisher publisher;
        private final List<String> calls;
        private DomainEventSubscriptions subscriptions;

        private CloseDuringNestedPublishListener(
                GreenrobotDomainEventPublisher publisher, List<String> calls) {
            this.publisher = publisher;
            this.calls = calls;
        }

        @Subscribe
        public void onEvent(SampleEvent event) {
            if (event.name().equals("outer")) {
                calls.add("outer started");
                publisher.publish(new SampleEvent("nested"));
                subscriptions.unregister(this);
                calls.add("outer finished");
            } else {
                calls.add("nested delivered");
            }
        }
    }

    public static final class ConcurrentListener {
        private final CountDownLatch firstStarted;
        private final CountDownLatch bothStarted;
        private final AtomicInteger activeCalls;
        private final AtomicInteger maxConcurrentCalls;

        private ConcurrentListener(
                CountDownLatch firstStarted,
                CountDownLatch bothStarted,
                AtomicInteger activeCalls,
                AtomicInteger maxConcurrentCalls) {
            this.firstStarted = firstStarted;
            this.bothStarted = bothStarted;
            this.activeCalls = activeCalls;
            this.maxConcurrentCalls = maxConcurrentCalls;
        }

        @Subscribe
        public void onEvent(SampleEvent event) {
            int active = activeCalls.incrementAndGet();
            maxConcurrentCalls.accumulateAndGet(active, Math::max);
            firstStarted.countDown();
            bothStarted.countDown();
            try {
                if (!bothStarted.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Expected concurrent event delivery");
                }
            } catch (InterruptedException failure) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(failure);
            } finally {
                activeCalls.decrementAndGet();
            }
        }
    }
}
