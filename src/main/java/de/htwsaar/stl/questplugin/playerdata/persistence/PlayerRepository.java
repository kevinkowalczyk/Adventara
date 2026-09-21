package de.htwsaar.stl.questplugin.playerdata.persistence;

import java.util.OptionalLong;
import java.util.UUID;

/**
 * Resolves the public player UUID to the internal database identifier.
 */
public interface PlayerRepository {

    OptionalLong findId(UUID player);

    long getOrCreate(UUID player);
}
