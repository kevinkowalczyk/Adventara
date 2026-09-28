package de.htwsaar.stl.adventara.playerdata.domain.events;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class PlayerJoinedEvent implements PlayerEvent {

    private final UUID player;
}
