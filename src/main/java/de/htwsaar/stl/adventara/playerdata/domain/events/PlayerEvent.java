package de.htwsaar.stl.adventara.playerdata.domain.events;

import de.htwsaar.stl.adventara.shared.domain.DomainEvent;
import java.util.UUID;

public interface PlayerEvent extends DomainEvent {

    UUID getPlayer();

}