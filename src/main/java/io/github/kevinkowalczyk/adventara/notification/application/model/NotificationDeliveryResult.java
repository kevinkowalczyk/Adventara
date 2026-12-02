package io.github.kevinkowalczyk.adventara.notification.application.model;

/** Synchronous output-handoff result, not confirmation that the recipient saw the notification. */
public enum NotificationDeliveryResult {
    /** The platform accepted the notification output; this does not confirm client visibility. */
    DELIVERED,
    /** The recipient was offline or could not be resolved, so the active sequence is discarded. */
    UNAVAILABLE,
    /** Output failed; it may have partially occurred and is consumed without retry. */
    FAILED
}
