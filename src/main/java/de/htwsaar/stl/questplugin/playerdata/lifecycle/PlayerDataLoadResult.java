package de.htwsaar.stl.questplugin.playerdata.lifecycle;

import java.util.UUID;

public record PlayerDataLoadResult(UUID player, long generation, boolean applied) {
}
