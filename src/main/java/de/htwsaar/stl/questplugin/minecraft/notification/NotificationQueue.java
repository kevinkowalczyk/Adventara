package de.htwsaar.stl.questplugin.minecraft.notification;

import lombok.Getter;
import lombok.Setter;

import java.util.LinkedList;
import java.util.Queue;

public class NotificationQueue {

    private final Queue<NotificationMessage> queue;
    @Getter @Setter
    private boolean processing;

    public NotificationQueue() {
        queue = new LinkedList<>();
    }

    public void add(NotificationMessage notificationMessage) {
        queue.add(notificationMessage);
    }

    public NotificationMessage poll() {
        return queue.poll();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }

    public int size() {
        return queue.size();
    }
}