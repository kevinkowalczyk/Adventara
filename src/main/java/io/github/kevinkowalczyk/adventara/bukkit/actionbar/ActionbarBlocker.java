package io.github.kevinkowalczyk.adventara.bukkit.actionbar;

import java.util.UUID;

/**
 * Lets a feature hold a player's action bar for longer than one message, e.g. while a
 * conversation shows its choices there. Implemented in feature adapters.
 */
public interface ActionbarBlocker {

    /** @return whether a message of the given priority must not replace the current one */
    boolean blocks(UUID playerId, ActionbarPriority priority);
}
