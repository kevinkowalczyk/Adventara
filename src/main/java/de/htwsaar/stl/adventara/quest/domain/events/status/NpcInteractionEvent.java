package de.htwsaar.stl.adventara.quest.domain.events.status;

import de.htwsaar.stl.adventara.debug.DebuggableEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Fired when a player interacts with an NPC that can offer a quest.
 */
@Getter
@RequiredArgsConstructor
public class NpcInteractionEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final String questKey;
    private final String npcId;

    @Override
    public String debugDescription() {
        return "quest=%s, npc=%s".formatted(questKey, npcId);
    }
}
