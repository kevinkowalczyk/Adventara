package io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound;

import java.util.UUID;

/** Tells platform listeners whether a player is in a conversation. */
public interface DialogueSessionQuery {
    boolean isActive(UUID player);
}
