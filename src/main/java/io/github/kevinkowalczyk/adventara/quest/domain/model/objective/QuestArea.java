package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.Objects;
import java.util.Optional;

/** A horizontal circle in one world, including its boundary and ignoring height. */
public record QuestArea(
        String worldName,
        double centerX,
        double centerZ,
        double radius,
        Optional<String> displayName
) {

    public QuestArea(String worldName, double centerX, double centerZ, double radius) {
        this(worldName, centerX, centerZ, radius, Optional.empty());
    }

    public QuestArea {
        Objects.requireNonNull(displayName, "displayName");
        displayName = displayName.map(String::strip).filter(name -> !name.isBlank());
        Objects.requireNonNull(worldName, "worldName");
        if (worldName.isBlank()) {
            throw new IllegalArgumentException("worldName must not be blank");
        }
        if (!Double.isFinite(centerX) || !Double.isFinite(centerZ)) {
            throw new IllegalArgumentException("Area center coordinates must be finite");
        }
        if (!Double.isFinite(radius) || radius <= 0) {
            throw new IllegalArgumentException("Area radius must be finite and positive");
        }
    }

    /**
     * Checks the world and horizontal distance against the inclusive radius.
     *
     * @param position the position to check
     * @return whether the position belongs to this area
     */
    public boolean contains(WorldPosition position) {
        Objects.requireNonNull(position, "position");
        return worldName.equals(position.worldName())
                && Math.hypot(position.x() - centerX, position.z() - centerZ) <= radius;
    }
}
