package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area;

import java.util.Optional;

/**
 * A validated horizontal circle of {@code areas.yml}, which quests and encounters refer to by its id.
 *
 * @param name name shown to players, if the area has one
 */
public record Area(String world, double centerX, double centerZ, double radius, Optional<String> name) {
}
