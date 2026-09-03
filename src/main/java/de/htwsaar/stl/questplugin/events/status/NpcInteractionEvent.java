package de.htwsaar.stl.questplugin.events.status;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Fired when a player interacts with an NPC that can offer a quest.
 */
@Getter
@RequiredArgsConstructor
public class NpcInteractionEvent {

    private final UUID player;
    private final String questName;
    private final String npcId;

}