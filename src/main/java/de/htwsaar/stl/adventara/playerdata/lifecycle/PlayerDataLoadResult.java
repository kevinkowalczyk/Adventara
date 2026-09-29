package de.htwsaar.stl.adventara.playerdata.lifecycle;

import java.util.UUID;

public record PlayerDataLoadResult(UUID player, long generation, boolean applied) {
}
