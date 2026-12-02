package io.github.kevinkowalczyk.adventara.bukkit.coalescing;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Tracks one pending task per key while preventing retired tickets from releasing newer work. */
final class TaskTicketRegistry<K> {

    private final ConcurrentMap<K, Ticket> pending = new ConcurrentHashMap<>();

    Optional<Ticket> acquire(K key) {
        Ticket ticket = new Ticket();
        return pending.putIfAbsent(key, ticket) == null
                ? Optional.of(ticket)
                : Optional.empty();
    }

    void release(K key, Ticket ticket) {
        pending.remove(key, ticket);
    }

    boolean isCurrent(K key, Ticket ticket) {
        return pending.get(key) == ticket;
    }

    void releaseUnlessScheduled(K key, Ticket ticket, boolean wasScheduled) {
        if (!wasScheduled) {
            release(key, ticket);
        }
    }

    void cancel(K key) {
        pending.remove(key);
    }

    static final class Ticket {

        private Ticket() {
        }
    }
}
