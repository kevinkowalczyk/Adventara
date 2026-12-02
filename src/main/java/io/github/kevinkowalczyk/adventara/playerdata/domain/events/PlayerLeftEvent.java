package io.github.kevinkowalczyk.adventara.playerdata.domain.events;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class PlayerLeftEvent implements PlayerEvent {
    private final UUID player;
}
