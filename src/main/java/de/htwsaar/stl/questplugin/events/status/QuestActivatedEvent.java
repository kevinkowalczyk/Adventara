package de.htwsaar.stl.questplugin.events.status;

import de.htwsaar.stl.questplugin.debug.DebuggableEvent;
import de.htwsaar.stl.questplugin.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Fired when a quest is activated by a player.
 */
@RequiredArgsConstructor
@Getter
public class QuestActivatedEvent implements PlayerEvent, DebuggableEvent {
    private final UUID player;
    private final String questName;

    @Override
    public String debugDescription() {
        return "quest=%s"
                .formatted(questName);
    }
}
