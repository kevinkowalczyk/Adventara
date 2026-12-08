package io.github.kevinkowalczyk.adventara.quest.domain.events.status;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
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
    private final QuestId questId;
    private final NpcId npcId;

    @Override
    public String debugDescription() {
        return "quest=%s, npc=%s".formatted(questId, npcId);
    }
}
