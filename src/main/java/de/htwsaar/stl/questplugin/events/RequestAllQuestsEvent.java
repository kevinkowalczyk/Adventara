package de.htwsaar.stl.questplugin.events;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class RequestAllQuestsEvent {

    private final UUID player;

}
