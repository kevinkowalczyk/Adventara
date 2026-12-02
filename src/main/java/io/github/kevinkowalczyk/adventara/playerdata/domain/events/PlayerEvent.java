package io.github.kevinkowalczyk.adventara.playerdata.domain.events;

import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.UUID;

public interface PlayerEvent extends DomainEvent {

    UUID getPlayer();

}