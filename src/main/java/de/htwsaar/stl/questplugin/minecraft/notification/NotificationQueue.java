package de.htwsaar.stl.questplugin.minecraft.notification;

import lombok.Getter;
import lombok.Setter;

import java.util.Comparator;
import java.util.PriorityQueue;

public class NotificationQueue {

    private final PriorityQueue<Notification> queue;
    @Getter @Setter
    private boolean displaying;

    public NotificationQueue() {
        queue = new PriorityQueue<>(Comparator.comparing(Notification::priority));
    }

    public void add(Notification notification) {
        queue.add(notification);
    }

    public Notification poll() {
        return queue.poll();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }

    public int size() {
        return queue.size();
    }
}