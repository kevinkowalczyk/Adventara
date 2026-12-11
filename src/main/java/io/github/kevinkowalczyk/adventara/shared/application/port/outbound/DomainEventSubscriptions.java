package io.github.kevinkowalczyk.adventara.shared.application.port.outbound;

/**
 * Controls registration of objects that declare domain-event subscriber methods.
 *
 * <p>Implementations dispatch published events on the publishing thread. A nested publish from a
 * subscriber is queued until the current dispatch finishes. Concurrent publishers may invoke the
 * same subscriber concurrently. Unregistering prevents later dispatches from selecting the object,
 * but a subscriber already selected for an in-progress dispatch may still run.
 */
public interface DomainEventSubscriptions {

    /**
     * Registers the object's native {@code @Subscribe} methods. Repeated registration of the same
     * object is harmless.
     *
     * @param listener subscriber object; must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     * @throws RuntimeException if the subscriber declaration is invalid or registration fails
     */
    void register(Object listener);

    /**
     * Unregisters the object if it is registered. Repeated calls are harmless.
     *
     * @param listener subscriber object; must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    void unregister(Object listener);
}
