package de.htwsaar.stl.questplugin.events.status;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Fired when a quest becomes available to the player.
 */
@RequiredArgsConstructor
@Getter
public class QuestUnlockedEvent {
    private final UUID player;
    private final String questName;
}
