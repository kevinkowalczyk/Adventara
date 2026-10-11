package de.htwsaar.stl.adventara.bukkit.gui;

import java.util.Optional;
import java.util.UUID;

/** Reads the latest guidance line without depending on the feature that produces it. */
public interface GuidanceDisplayStatusQuery {
    Optional<GuidanceDisplaySnapshot> status(UUID playerId);
}
