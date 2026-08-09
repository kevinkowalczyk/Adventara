package de.htwsaar.stl.questplugin.events.progress;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class ProgressUpdatedEvent {
    private final UUID player;
    private final String questName;
}
