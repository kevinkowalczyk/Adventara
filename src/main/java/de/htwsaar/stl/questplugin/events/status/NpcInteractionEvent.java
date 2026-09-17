package de.htwsaar.stl.questplugin.events.status;

import de.htwsaar.stl.questplugin.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Fired when a player interacts with an NPC that can offer a quest.
 */
@Getter
@RequiredArgsConstructor
public class NpcInteractionEvent implements PlayerEvent {

    private final UUID player;
    private final String questName;
    private final String npcId;

}
