package de.htwsaar.stl.questplugin.events.progress;

import de.htwsaar.stl.questplugin.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class ProgressUpdatedEvent implements PlayerEvent {
    private final UUID player;
    private final String questName;
}
