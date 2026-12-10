package io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound;

import io.github.kevinkowalczyk.adventara.dialogue.domain.session.DialogueInput;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.UUID;

/** Starts, drives and ends a player's conversation with an NPC. */
public interface DialogueConversationUseCase {
    /**
     * Starts the NPC's selected dialogue, ending a running conversation first.
     *
     * @param player player who talks to the NPC
     * @param npcId NPC to talk to
     * @param heldInput keys held right now; they trigger nothing until released and pressed again
     * @return false when the NPC has no available dialogue, so the caller can open the quest menu;
     *         true when the interaction was handled, including when the player is unavailable or
     *         cannot be locked
     */
    boolean start(UUID player, NpcId npcId, DialogueInput heldInput);

    /**
     * Applies newly pressed keys to the running conversation; ignored without a locked session.
     *
     * @param player player whose input changed
     * @param input keys held now
     */
    void handleInput(UUID player, DialogueInput input);

    /** Ends the player's running conversation, if any, and releases the movement lock. */
    void endCurrent(UUID player);
}
