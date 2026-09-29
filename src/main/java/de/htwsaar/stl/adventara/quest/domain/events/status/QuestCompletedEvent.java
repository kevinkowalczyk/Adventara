package de.htwsaar.stl.adventara.quest.domain.events.status;

import de.htwsaar.stl.adventara.debug.DebuggableEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Fired when a player completes a quest.
 */
@Getter
@RequiredArgsConstructor
public class QuestCompletedEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final Quest quest;

    @Override
    public String debugDescription() {
        return "quest=%s"
                .formatted(quest.getId());
    }
}
