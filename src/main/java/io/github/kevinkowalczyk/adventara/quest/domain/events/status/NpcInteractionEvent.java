package io.github.kevinkowalczyk.adventara.quest.domain.events.status;

import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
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
