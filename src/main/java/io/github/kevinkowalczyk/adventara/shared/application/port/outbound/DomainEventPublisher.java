package io.github.kevinkowalczyk.adventara.shared.application.port.outbound;

import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;

/** Publishes domain events without exposing the event transport to application services. */
public interface DomainEventPublisher {

    /**
     * Publishes an event synchronously in the caller's execution context, without scheduling
     * or automatic retries. Subscriber failures retain the existing transport's isolation.
     * Reentrant publication may be queued until the current dispatch unwinds; publication
     * does not imply a player or region scheduler context.
     *
     * @param event immutable description of a domain occurrence
     * @throws NullPointerException if event is null
     */
    void publish(DomainEvent event);
}
