package io.github.kevinkowalczyk.adventara.debug;

/**
 * Provides optional, human-readable context for an event shown by the debug logger.
 *
 * <p>The returned text must describe the event without exposing sensitive data or
 * changing application state.</p>
 */
public interface DebuggableEvent {

    /**
     * Returns the event-specific details to append to a debug log entry.
     */
    String debugDescription();
}
