package io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.List;
import java.util.Optional;

/**
 * Reads validated dialogue definitions for application use cases.
 * Reads may originate on any thread and perform no live platform access. Implementations expose
 * the startup catalogue without database I/O; unknown identifiers yield empty results.
 */
public interface DialogueDefinitionSource {

    /**
     * Finds all configured conversations assigned to an NPC in their configured order.
     *
     * @param npcId the stable NPC identifier
     * @return the conversations assigned to the NPC, or an empty list when there are none
     */
    List<Dialogue> findByNpcId(NpcId npcId);

    /**
     * Finds a configured conversation by its stable identifier.
     *
     * @param dialogueId the conversation identifier
     * @return the conversation when it exists
     */
    Optional<Dialogue> find(DialogueId dialogueId);
}
