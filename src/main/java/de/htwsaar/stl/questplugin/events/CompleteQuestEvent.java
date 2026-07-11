package de.htwsaar.stl.questplugin.events;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class CompleteQuestEvent {
    private final UUID player;
    private final String quest;
}
