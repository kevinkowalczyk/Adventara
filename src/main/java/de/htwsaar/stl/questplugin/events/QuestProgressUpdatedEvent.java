package de.htwsaar.stl.questplugin.events;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class QuestProgressUpdatedEvent {

    private final UUID player;
    private final String questName;
    private final Map<String, Integer> progress;
}
