package de.htwsaar.stl.questplugin.events.status;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class NpcInteractionEvent {

    private final UUID player;
    private final String questName;
    private final String npcId;

}