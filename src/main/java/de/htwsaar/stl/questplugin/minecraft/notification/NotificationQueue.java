package de.htwsaar.stl.questplugin.minecraft.notification;

import lombok.Getter;
import lombok.Setter;

import java.util.LinkedList;
import java.util.Queue;

public class NotificationQueue {

    private final Queue<Notification> queue;
    @Getter @Setter
    private boolean displaying;

    public NotificationQueue() {
        queue = new LinkedList<>();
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