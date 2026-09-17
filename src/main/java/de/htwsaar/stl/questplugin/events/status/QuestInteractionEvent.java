package de.htwsaar.stl.questplugin.events.status;

import de.htwsaar.stl.questplugin.debug.DebuggableEvent;
import de.htwsaar.stl.questplugin.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Fired when a player interacts with a quest (e.g. clicking it in the menu)
 */
@Getter
@RequiredArgsConstructor
public class QuestInteractionEvent implements PlayerEvent, DebuggableEvent {
    private final UUID player;
    private final String questName;

    @Override
    public String debugDescription() {
        return "quest=%s"
                .formatted(questName);
    }
}
