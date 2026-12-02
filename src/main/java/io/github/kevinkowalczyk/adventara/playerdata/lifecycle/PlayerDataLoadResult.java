package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import java.util.UUID;

/**
 * Outcome of loading one login's player data.
 *
 * @param player the player who joined
 * @param generation the login the data was loaded for
 * @param applied whether the data reached the caches; {@code false} if a newer login superseded it
 */
public record PlayerDataLoadResult(UUID player, long generation, boolean applied) {
}
