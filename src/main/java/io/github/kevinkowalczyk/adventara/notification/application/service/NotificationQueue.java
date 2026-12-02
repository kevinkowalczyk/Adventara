package io.github.kevinkowalczyk.adventara.notification.application.service;

import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import java.util.Comparator;
import java.util.Objects;
import java.util.PriorityQueue;

/** Bounded priority queue with FIFO ordering within each priority. Owner must serialize access. */
public final class NotificationQueue {

    private static final Comparator<Entry> DELIVERY_ORDER = Comparator
            .comparing((Entry entry) -> entry.notification().priority())
            .thenComparingLong(Entry::sequence);

    private final PriorityQueue<Entry> notifications = new PriorityQueue<>(DELIVERY_ORDER);
    private final int capacity;
    private long nextSequence;

    public NotificationQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
    }

    /**
     * Preserves earlier messages; higher priorities may replace the newest lowest-priority entry.
     */
    public boolean add(Notification notification) {
        Objects.requireNonNull(notification, "notification");
        Objects.requireNonNull(notification.priority(), "notification.priority");
        if (notifications.size() == capacity) {
            Entry displaced = notifications.stream().max(DELIVERY_ORDER).orElseThrow();
            if (notification.priority().compareTo(displaced.notification().priority()) >= 0) {
                return false;
            }
            notifications.remove(displaced);
        }
        notifications.add(new Entry(notification, nextSequence++));
        return true;
    }

    public Notification poll() {
        Entry next = notifications.poll();
        return next == null ? null : next.notification();
    }

    public int size() {
        return notifications.size();
    }

    public void clear() {
        notifications.clear();
    }

    private record Entry(Notification notification, long sequence) {}
}
