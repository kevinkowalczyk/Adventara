package io.github.kevinkowalczyk.adventara.bukkit.gui.guidance;

import java.util.Optional;
import java.util.UUID;

/** Reads the latest guidance line without depending on the feature that produces it. */
public interface GuidanceDisplayStatusQuery {
    Optional<GuidanceDisplaySnapshot> status(UUID playerId);
}
