package de.htwsaar.stl.questplugin.events.status;

import de.htwsaar.stl.questplugin.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Fired when a player completes all objectives of an active quest.
 */
@Getter
@RequiredArgsConstructor
public class QuestReadyEvent implements PlayerEvent {
    private final UUID player;
    private final String questName;
}
