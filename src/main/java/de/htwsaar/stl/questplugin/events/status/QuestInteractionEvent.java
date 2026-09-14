package de.htwsaar.stl.questplugin.events.status;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Fired when a player interacts with a quest (e.g. clicking it in the menu)
 */
@Getter
@RequiredArgsConstructor
public class QuestInteractionEvent {
    private final UUID player;
    private final String questName;
}