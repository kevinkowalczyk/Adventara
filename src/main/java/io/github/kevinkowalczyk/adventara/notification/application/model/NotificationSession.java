package io.github.kevinkowalczyk.adventara.notification.application.model;

import java.util.Objects;
import java.util.UUID;

/** Identifies one recipient's active notification sequence across logout and rejoin. */
public record NotificationSession(UUID token) {

    public NotificationSession {
        Objects.requireNonNull(token, "token");
    }
}
