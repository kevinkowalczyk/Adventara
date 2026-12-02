package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.exception;

/** NPC definitions could not be loaded or are invalid. */
public class NpcException extends RuntimeException {
    public NpcException(String message) {
        super(message);
    }

    public NpcException(String message, Throwable cause) {
        super(message, cause);
    }
}
