package de.htwsaar.stl.questplugin.events.status;

import de.htwsaar.stl.questplugin.debug.DebuggableEvent;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.events.PlayerEvent;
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
                .formatted(quest.getName());
    }
}
