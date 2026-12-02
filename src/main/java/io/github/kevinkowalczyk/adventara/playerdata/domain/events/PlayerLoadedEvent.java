package io.github.kevinkowalczyk.adventara.playerdata.domain.events;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Published once after post-load checks have made the originating login ready. */
@RequiredArgsConstructor
@Getter
public class PlayerLoadedEvent implements PlayerEvent {
    private final UUID player;
    private final long generation;
}
