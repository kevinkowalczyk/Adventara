package de.htwsaar.stl.questplugin.events;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class QuestRequest {

    private final UUID player;

}
