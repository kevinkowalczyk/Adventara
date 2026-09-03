package de.htwsaar.stl.questplugin.events.status;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Fired when a quest is activated by a player.
 */
@RequiredArgsConstructor
@Getter
public class QuestActivatedEvent {
    private final UUID player;
    private final String questName;
}
